package com.Mini_OTA.rebuild.services.User;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

// docs/modules/search/email-domain-testing.md — GET /api/v1/admin/users/email-domains.
//
// Runs on the local dev MySQL (application.properties / .env), NOT Testcontainers:
// the native query uses SUBSTRING_INDEX and MySQL collation, so H2 is useless here.
// The class is @Transactional: every row seeded here (users, roles, role_permissions)
// is rolled back after each test. MockMvc runs in the test thread, so the request
// joins the same transaction and sees the uncommitted seed rows.
//
// The dev DB already holds real users (e.g. gmail.com, miniota.local), so exact-list
// assertions are impossible: tests assert contains / doesNotContain / exactly-once /
// sorted / well-formed. "Disappears" cases use domains checked to be absent from the
// pre-existing data (assumption -> skipped otherwise), or unique per-run domains.
// Pre-existing rows are never modified or deleted.
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class UserEmailDomainsIntegrationTest {
    private static final String URL = "/api/v1/admin/users/email-domains";
    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtUtils jwtUtils;
    @Autowired private JwtEncoder jwtEncoder;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PermissionsRepository permissionsRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String tag;
    private User reader;     // has USER_READ_ALL
    private User noReader;   // authenticated, without USER_READ_ALL
    private final Map<String, Long> seeded = new HashMap<>();

    record Resp(int status, String contentType, JsonNode body, String raw) {}

    @BeforeEach
    void seed() {
        tag = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        seeded.clear();

        Permission readAll = permissionsRepository.findAll().stream()
                .filter(p -> "USER_READ_ALL".equals(p.getPermissionName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("USER_READ_ALL not seeded (StartupRunner)"));
        Permission unrelated = permissionsRepository.findAll().stream()
                .filter(p -> "WISHLIST_READ".equals(p.getPermissionName()))
                .findFirst().orElse(null);

        Role readerRole = newRole("READER", readAll);
        Role noReaderRole = unrelated == null ? newRole("NOREAD") : newRole("NOREAD", unrelated);
        // Callers use a base-seed domain so they add no extra domain of their own.
        reader = newUser("it.reader." + tag + "@company.vn", readerRole);
        noReader = newUser("it.noreader." + tag + "@company.vn", noReaderRole);

        // Base seed (spec): these exact emails don't exist in the dev DB.
        for (String email : List.of(
                "nguyenvana@gmail.com",
                "tranthic@gmail.com",
                "nguyenvanb@yahoo.com",
                "a_b@company.vn",
                "hr@mail.company.vn")) {
            insertEmail(email);
        }
    }

    // ------------------------------------------------------------------ helpers

    private Role newRole(String name, Permission... perms) {
        Role role = new Role();
        role.setRoleName("IT_EMAILDOM_" + name + "_" + tag);
        role.setLevel(900);
        role.setActive(true);
        role.setIsDefault(false);
        role.setDescription("email-domain integration test role");
        role.setPermissions(new HashSet<>(Arrays.asList(perms)));
        return roleRepository.saveAndFlush(role);
    }

    private User newUser(String email, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setFullName("Email Domain IT");
        user.setUserName("it_emaildom_" + tag + "_" + email.hashCode());
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRoleEntity(role);
        return userRepository.saveAndFlush(user);
    }

    // Native INSERT: bypasses entity validation so NULL / "" / "abc@" etc. can be stored.
    private long insertEmail(String email) {
        jdbc.update("INSERT INTO users (email, full_name, require_password_change, created_at) VALUES (?, ?, 0, NOW(6))",
                email, "Email Domain IT");
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        if (email != null) {
            seeded.put(email, id);
        }
        return id;
    }

    private void deleteSeeded(String email) {
        Long id = Objects.requireNonNull(seeded.remove(email), "not a seeded row: " + email);
        assertEquals(1, jdbc.update("DELETE FROM users WHERE id = ?", id));
    }

    // Pre-existing (non-seeded) users with this domain, so "gone" cases can be guarded.
    private long preExistingUsersWithDomain(String domain) {
        List<Long> ids = new ArrayList<>(seeded.values());
        ids.add(reader.getId());
        ids.add(noReader.getId());
        String notIn = String.join(",", ids.stream().map(String::valueOf).toList());
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email LIKE '%_@_%' "
                        + "AND LOWER(TRIM(SUBSTRING_INDEX(email, '@', -1))) = ? AND id NOT IN (" + notIn + ")",
                Long.class, domain);
    }

    private String bearer(User user) {
        return "Bearer " + jwtUtils.createAccessToken(user);
    }

    private Resp call(HttpMethod method, String url, String authorization) throws Exception {
        MockHttpServletRequestBuilder req = request(method, url).characterEncoding(StandardCharsets.UTF_8);
        if (authorization != null) {
            req.header("Authorization", authorization);
        }
        MvcResult result = mockMvc.perform(req).andReturn();
        String raw = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node = raw == null || raw.isBlank() ? JSON.nullNode() : JSON.readTree(raw);
        return new Resp(result.getResponse().getStatus(), result.getResponse().getContentType(), node, raw);
    }

    // GET as the USER_READ_ALL caller; asserts 200 and the FormatResponse wrapper.
    private List<String> domains(String url) throws Exception {
        Resp r = call(HttpMethod.GET, url, bearer(reader));
        assertEquals(200, r.status(), r.raw());
        assertEquals(200, r.body().get("statuscode").asInt(), r.raw());
        JsonNode data = r.body().get("data");
        assertNotNull(data, r.raw());
        assertTrue(data.isArray(), "data must be a JSON array: " + r.raw());
        List<String> out = new ArrayList<>();
        for (JsonNode n : data) {
            out.add(n.isNull() ? null : n.isTextual() ? n.asText() : "<non-string:" + n + ">");
        }
        return out;
    }

    private List<String> domains() throws Exception {
        return domains(URL);
    }

    private static long count(List<String> list, String value) {
        return list.stream().filter(s -> Objects.equals(s, value)).count();
    }

    private static void assertOnce(List<String> list, String value) {
        assertEquals(1, count(list, value), "'" + value + "' must appear exactly once in " + list);
    }

    private static void assertSorted(List<String> list) {
        assertFalse(list.contains(null), "no null element: " + list);
        List<String> sorted = new ArrayList<>(list);
        sorted.sort(Comparator.naturalOrder());
        assertEquals(sorted, list, "result must be sorted A-Z");
    }

    private static void assertWellFormed(List<String> list) {
        assertFalse(list.contains(null), "no null element: " + list);
        for (String d : list) {
            assertFalse(d.isBlank(), "blank element in " + list);
            assertFalse(d.contains("@"), "element contains '@': '" + d + "'");
            assertFalse(d.chars().anyMatch(Character::isWhitespace), "element contains whitespace: '" + d + "'");
            assertEquals(d.toLowerCase(Locale.ROOT), d, "element not lowercase: '" + d + "'");
        }
        assertEquals(new HashSet<>(list).size(), list.size(), "duplicates in " + list);
        assertSorted(list);
    }

    // ------------------------------------------------------------------ A. Core behavior

    @Test
    @DisplayName("#1 Base seed -> contains company.vn, gmail.com, mail.company.vn, yahoo.com, HTTP 200")
    void c01_baseSeed_returnsSeedDomains() throws Exception {
        List<String> d = domains();
        assertTrue(d.containsAll(List.of("company.vn", "gmail.com", "mail.company.vn", "yahoo.com")), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#2 Base seed (gmail.com used by 2 seeded users) -> gmail.com exactly once")
    void c02_baseSeed_gmailOnce() throws Exception {
        assertOnce(domains(), "gmail.com");
    }

    @Test
    @DisplayName("#3 Base seed -> sorted A-Z")
    void c03_baseSeed_sorted() throws Exception {
        assertSorted(domains());
    }

    @Test
    @DisplayName("#4 Base seed -> no duplicates; each base domain exactly once")
    void c04_baseSeed_noDuplicates() throws Exception {
        List<String> d = domains();
        assertEquals(new HashSet<>(d).size(), d.size(), "duplicates in " + d);
        for (String dom : List.of("company.vn", "gmail.com", "mail.company.vn", "yahoo.com")) {
            assertOnce(d, dom);
        }
    }

    @Test
    @Disabled("Dev DB already holds real users; the users table can't be emptied (pre-existing rows must not be deleted)")
    @DisplayName("#5 Empty users table -> [] with HTTP 200")
    void c05_emptyTable_emptyList() {
    }

    @Test
    @Disabled("Dev DB already holds real users; an exact single-element result ['outlook.com'] can't be produced")
    @DisplayName("#6 Only one user x@outlook.com -> [\"outlook.com\"]")
    void c06_onlyOneUser_singleDomain() {
    }

    // ------------------------------------------------------------------ B. Normalization

    @Test
    @DisplayName("#7 Add levand@GMAIL.COM -> single gmail.com, no GMAIL.COM")
    void c07_upperCaseMerged() throws Exception {
        insertEmail("levand@GMAIL.COM");
        List<String> d = domains();
        assertOnce(d, "gmail.com");
        assertFalse(d.contains("GMAIL.COM"), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#8 Add mixed@GmAiL.cOm -> merged into gmail.com")
    void c08_mixedCaseMerged() throws Exception {
        insertEmail("mixed@GmAiL.cOm");
        List<String> d = domains();
        assertOnce(d, "gmail.com");
        assertFalse(d.contains("GmAiL.cOm"), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#9 Add 'space@gmail.com ' (trailing space) -> merged into gmail.com")
    void c09_trailingSpaceMerged() throws Exception {
        insertEmail("space@gmail.com ");
        // Same on a domain that exists nowhere else, so the trimmed value must come from this row.
        String unique = "trail-" + tag + ".vn";
        insertEmail("space@" + unique + " ");
        List<String> d = domains();
        assertOnce(d, "gmail.com");
        assertFalse(d.contains(" gmail.com"), d.toString());
        assertFalse(d.contains("gmail.com "), d.toString());
        assertOnce(d, unique);
        assertFalse(d.contains(unique + " "), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#10 Add ABC@NEWDOMAIN.VN -> newdomain.vn lowercase")
    void c10_upperOnlyDomainLowercased() throws Exception {
        assumeTrue(preExistingUsersWithDomain("newdomain.vn") == 0, "dev DB already has newdomain.vn");
        insertEmail("ABC@NEWDOMAIN.VN");
        List<String> d = domains();
        assertOnce(d, "newdomain.vn");
        assertFalse(d.contains("NEWDOMAIN.VN"), d.toString());
        assertWellFormed(d);
    }

    // ------------------------------------------------------------------ C. Domain parsing

    @Test
    @DisplayName("#11 hr@mail.company.vn + a_b@company.vn -> both kept, not merged")
    void c11_subdomainNotMerged() throws Exception {
        List<String> d = domains();
        assertOnce(d, "mail.company.vn");
        assertOnce(d, "company.vn");
    }

    @Test
    @DisplayName("#12 user@sub.domain.co.uk -> sub.domain.co.uk kept as-is")
    void c12_multiLevelDomainKept() throws Exception {
        insertEmail("user@sub.domain.co.uk");
        List<String> d = domains();
        assertOnce(d, "sub.domain.co.uk");
        assertFalse(d.contains("co.uk"), d.toString());
        assertFalse(d.contains("uk"), d.toString());
    }

    @Test
    @DisplayName("#13 first.last+tag@gmail.com -> gmail.com (dots/plus in local part ignored)")
    void c13_dotsAndPlusInLocalPart() throws Exception {
        insertEmail("first.last+tag@gmail.com");
        String unique = "plus-" + tag + ".vn";
        insertEmail("first.last+tag@" + unique);
        List<String> d = domains();
        assertOnce(d, "gmail.com");
        assertOnce(d, unique);
        assertTrue(d.stream().noneMatch(s -> s.contains("+") || s.startsWith("last")), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#14 a_b@company.vn -> company.vn (underscore in local part ignored)")
    void c14_underscoreInLocalPart() throws Exception {
        String unique = "under-" + tag + ".vn";
        insertEmail("x_y_z@" + unique);
        List<String> d = domains();
        assertOnce(d, "company.vn");
        assertOnce(d, unique);
        assertTrue(d.stream().noneMatch(s -> s.contains("a_b") || s.contains("x_y_z")), d.toString());
    }

    @Test
    @DisplayName("#15 weird@a@b.com -> domain after the LAST '@' -> b.com")
    void c15_twoAtSigns_lastAtWins() throws Exception {
        assumeTrue(preExistingUsersWithDomain("b.com") == 0, "dev DB already has b.com");
        insertEmail("weird@a@b.com");
        List<String> d = domains();
        assertOnce(d, "b.com");
        assertFalse(d.contains("a@b.com"), d.toString());
        assertWellFormed(d);
    }

    // ------------------------------------------------------------------ D. Invalid data excluded

    @Test
    @DisplayName("#16 email = NULL -> excluded, no null in result")
    void c16_nullEmailExcluded() throws Exception {
        insertEmail(null);
        insertEmail(null); // NULL is allowed many times under the UNIQUE index
        Resp r = call(HttpMethod.GET, URL, bearer(reader));
        assertEquals(200, r.status(), r.raw());
        for (JsonNode n : r.body().get("data")) {
            assertFalse(n.isNull(), "null element in " + r.raw());
        }
        assertWellFormed(domains());
    }

    @Test
    @DisplayName("#17 email = \"\" -> excluded, no \"\" in result")
    void c17_emptyEmailExcluded() throws Exception {
        assumeTrue(jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ''", Long.class) == 0,
                "a pre-existing '' email row exists (UNIQUE) - can't insert another");
        insertEmail("");
        List<String> d = domains();
        assertFalse(d.contains(""), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#18 email = invalidemail (no '@') -> excluded")
    void c18_noAtSignExcluded() throws Exception {
        insertEmail("invalidemail");
        List<String> d = domains();
        assertFalse(d.contains("invalidemail"), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#19 email = abc@ (nothing after '@') -> excluded, no \"\"")
    void c19_nothingAfterAtExcluded() throws Exception {
        insertEmail("abc@");
        insertEmail("abc2." + tag + "@ "); // only whitespace after '@'
        List<String> d = domains();
        assertFalse(d.contains(""), d.toString());
        assertFalse(d.contains("abc@"), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#20 email = @gmail.com (nothing before '@') -> excluded")
    void c20_nothingBeforeAtExcluded() throws Exception {
        insertEmail("@gmail.com");
        // gmail.com also exists in the dev DB / base seed, so prove exclusion on a domain only this row has.
        String unique = "noLocal-" + tag + ".vn";
        insertEmail("@" + unique);
        List<String> d = domains();
        assertOnce(d, "gmail.com");
        assertFalse(d.contains(unique.toLowerCase(Locale.ROOT)), d.toString());
        assertWellFormed(d);
    }

    // ------------------------------------------------------------------ E. Data changes

    @Test
    @DisplayName("#21 Base seed, add x@outlook.com -> outlook.com included, still sorted")
    void c21_addUser_newDomainAppears() throws Exception {
        boolean outlookPreExisting = preExistingUsersWithDomain("outlook.com") > 0;
        if (!outlookPreExisting) {
            assertFalse(domains().contains("outlook.com"));
        }
        insertEmail("x@outlook.com");
        List<String> d = domains();
        assertOnce(d, "outlook.com");
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#22 Base seed, delete the only yahoo.com user -> yahoo.com gone")
    void c22_deleteOnlyUser_domainGone() throws Exception {
        assumeTrue(preExistingUsersWithDomain("yahoo.com") == 0, "dev DB already has a yahoo.com user");
        assertOnce(domains(), "yahoo.com");
        deleteSeeded("nguyenvanb@yahoo.com");
        List<String> d = domains();
        assertFalse(d.contains("yahoo.com"), d.toString());
        assertWellFormed(d);
    }

    @Test
    @DisplayName("#23 Base seed, delete ONE of the two gmail users -> gmail.com still included")
    void c23_deleteOneOfTwo_domainStays() throws Exception {
        deleteSeeded("tranthic@gmail.com");
        assertOnce(domains(), "gmail.com");

        // gmail.com also has pre-existing dev users, so repeat on a domain only this test uses.
        String unique = "pair-" + tag + ".vn";
        insertEmail("one@" + unique);
        insertEmail("two@" + unique);
        deleteSeeded("one@" + unique);
        assertOnce(domains(), unique);
        deleteSeeded("two@" + unique);
        assertFalse(domains().contains(unique));
    }

    @Test
    @DisplayName("#24 Base seed, update nguyenvanb@yahoo.com -> nguyenvanb@hotmail.com -> hotmail in, yahoo out")
    void c24_updateEmail_domainSwapped() throws Exception {
        assumeTrue(preExistingUsersWithDomain("yahoo.com") == 0, "dev DB already has a yahoo.com user");
        Long id = seeded.get("nguyenvanb@yahoo.com");
        assertEquals(1, jdbc.update("UPDATE users SET email = ? WHERE id = ?", "nguyenvanb@hotmail.com", id));
        List<String> d = domains();
        assertOnce(d, "hotmail.com");
        assertFalse(d.contains("yahoo.com"), d.toString());
        assertWellFormed(d);
    }

    @Test
    @Disabled("User has no soft-delete field (deleted / isDeleted / status) - case not applicable")
    @DisplayName("#25 Soft-delete the only yahoo.com user -> yahoo.com gone")
    void c25_softDeleteOnlyUser() {
    }

    @Test
    @Disabled("User has no soft-delete field (deleted / isDeleted / status) - case not applicable")
    @DisplayName("#26 Soft-delete one gmail user -> gmail.com still included")
    void c26_softDeleteOneOfTwo() {
    }

    // ------------------------------------------------------------------ F. Security

    @Test
    @DisplayName("#27 No token -> 401")
    void c27_noToken_401() throws Exception {
        Resp r = call(HttpMethod.GET, URL, null);
        assertEquals(401, r.status(), r.raw());
        assertEquals(401, r.body().get("statuscode").asInt(), r.raw());
        JsonNode data = r.body().get("data");
        assertTrue(data == null || data.isNull(), "no domain data leaked: " + r.raw());
    }

    @Test
    @DisplayName("#28 Invalid or expired token -> 401")
    void c28_invalidOrExpiredToken_401() throws Exception {
        // Expired: signed with the app's own key/algorithm, valid in every way except exp.
        Instant past = Instant.now().minusSeconds(3600);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(past.minusSeconds(3600))
                .expiresAt(past)
                .subject(reader.getEmail())
                .claim("user", Map.of("id", reader.getId(), "email", reader.getEmail(), "name", "it"))
                .build();
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(JwtUtils.JWT_ALGORITHM).build(), claims)).getTokenValue();

        String valid = jwtUtils.createAccessToken(reader);
        for (String auth : List.of(
                "Bearer " + expired,
                "Bearer not.a.jwt",
                "Bearer " + valid + "x")) {         // tampered signature
            Resp r = call(HttpMethod.GET, URL, auth);
            assertEquals(401, r.status(), auth + " -> " + r.raw());
            assertEquals(401, r.body().get("statuscode").asInt(), r.raw());
        }
    }

    @Test
    @DisplayName("#29 Authenticated without USER_READ_ALL -> 403")
    void c29_withoutAuthority_403() throws Exception {
        Resp r = call(HttpMethod.GET, URL, bearer(noReader));
        assertEquals(403, r.status(), r.raw());
        assertEquals(403, r.body().get("statuscode").asInt(), r.raw());
        JsonNode data = r.body().get("data");
        assertTrue(data == null || data.isNull(), "no domain data leaked: " + r.raw());
    }

    @Test
    @DisplayName("#30 Authenticated with USER_READ_ALL -> 200")
    void c30_withAuthority_200() throws Exception {
        Resp r = call(HttpMethod.GET, URL, bearer(reader));
        assertEquals(200, r.status(), r.raw());
        assertEquals(200, r.body().get("statuscode").asInt(), r.raw());
        assertEquals("get all email domains", r.body().get("message").asText(), r.raw());
        assertTrue(r.body().get("data").isArray(), r.raw());
    }

    // ------------------------------------------------------------------ G. HTTP contract

    @Test
    @DisplayName("#31 GET with authority -> Content-Type application/json")
    void c31_contentTypeJson() throws Exception {
        Resp r = call(HttpMethod.GET, URL, bearer(reader));
        assertEquals(200, r.status(), r.raw());
        assertNotNull(r.contentType());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(r.contentType())),
                "Content-Type was " + r.contentType());
    }

    @Test
    @DisplayName("#32 POST / PUT / DELETE on the same path -> project behavior (POST 405; PUT/DELETE hit /admin/users/{id} -> 400)")
    void c32_otherMethods() throws Exception {
        String auth = bearer(reader);
        long before = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);

        // No POST mapping under /admin/users/** -> Spring MVC 405.
        Resp post = call(HttpMethod.POST, URL, auth);
        assertEquals(405, post.status(), "POST -> " + post.raw());

        // PUT /admin/users/{userId} and DELETE /admin/users/{id} match the path with
        // {id}="email-domains"; Long conversion fails before the method runs -> 400.
        Resp put = call(HttpMethod.PUT, URL, auth);
        assertEquals(400, put.status(), "PUT -> " + put.raw());
        Resp del = call(HttpMethod.DELETE, URL, auth);
        assertEquals(400, del.status(), "DELETE -> " + del.raw());

        // Nothing changed, and without a token every method is 401 first.
        assertEquals(before, jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class));
        for (HttpMethod m : List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE)) {
            assertEquals(401, call(m, URL, null).status(), m + " without token");
        }
    }

    @Test
    @DisplayName("#33 GET with extra query params (?foo=bar) -> ignored, same result")
    void c33_extraQueryParamsIgnored() throws Exception {
        List<String> plain = domains();
        List<String> withParams = domains(URL + "?foo=bar&page=0&size=1&filter=email~'x'");
        assertEquals(plain, withParams);
        assertTrue(withParams.containsAll(List.of("company.vn", "gmail.com", "mail.company.vn", "yahoo.com")));
    }

    @Test
    @DisplayName("#34 Every element is a non-blank String with no '@' and no spaces")
    void c34_elementsWellFormed() throws Exception {
        // Throw every edge row in at once, then check the whole response.
        insertEmail(null);
        insertEmail("invalidemail");
        insertEmail("abc@");
        insertEmail("@gmail.com");
        insertEmail("weird@a@b.com");
        insertEmail("space@gmail.com ");
        insertEmail("  lead." + tag + "@  Spaced-" + tag + ".VN  ");
        Resp r = call(HttpMethod.GET, URL, bearer(reader));
        assertEquals(200, r.status(), r.raw());
        for (JsonNode n : r.body().get("data")) {
            assertTrue(n.isTextual(), "non-string element " + n + " in " + r.raw());
        }
        List<String> d = domains();
        assertWellFormed(d);
        assertOnce(d, "spaced-" + tag + ".vn");
    }

    // ------------------------------------------------------------------ H. Volume

    @Test
    @DisplayName("#35 1,000 users across 50 domains -> all 50 present once, sorted, HTTP 200")
    void c35_volume() throws Exception {
        List<String> volumeDomains = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            volumeDomains.add(String.format("vol%02d-%s.test", i, tag));
        }
        List<Object[]> rows = new ArrayList<>(1000);
        for (int i = 0; i < 1000; i++) {
            String domain = volumeDomains.get(i % 50);
            // Mix the case on half the rows: they must still collapse into one lowercase domain.
            if (i % 2 == 1) {
                domain = domain.toUpperCase(Locale.ROOT);
            }
            rows.add(new Object[]{"vol" + i + "." + tag + "@" + domain, "Email Domain IT"});
        }
        jdbc.batchUpdate("INSERT INTO users (email, full_name, require_password_change, created_at) VALUES (?, ?, 0, NOW(6))", rows);
        assertEquals(1000L, jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email LIKE ?", Long.class,
                "vol%." + tag + "@%"));

        List<String> d = domains();
        for (String dom : volumeDomains) {
            assertOnce(d, dom);
        }
        assertEquals(50, d.stream().filter(s -> s.endsWith("-" + tag + ".test")).count());
        assertWellFormed(d);
    }
}
