package com.Mini_OTA.rebuild.services.User;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// docs/modules/search/UsersFilterTesting.md — Track B (search + role options + security).
// Section F (/email-domains) belongs to Track A.
//
// Runs on the local dev MySQL (.env datasource) inside a rolled-back test
// transaction; MockMvc executes in the same thread, so the request (JWT
// converter + search query) sees the uncommitted seed rows. No pre-existing
// row is modified.
//
// Isolation: real roles are levels 1-4 (StartupRunner). The caller gets a
// fresh role at level 700, so with the role-hierarchy rule (role.level >
// caller level) the only visible users are the test users at 701-703. A guard
// in @BeforeEach asserts no pre-existing user sits above level 700.
//
// Seed (spec table, adapted to the hierarchy):
//   nguyenvana@gmail.com  ADMIN-like (701)
//   nguyenvanb@yahoo.com  USER-like  (702)
//   tranthic@gmail.com    USER-like
//   a_b@company.vn        USER-like
//   abc@company.vn        USER-like
//   levand@gmail.com      GUEST-like (703)  (spec: null role — role-less users are hidden by the hierarchy)
//   norole.<tag>@gmail.com  no role -> must never be returned (deviation check)
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class UserSearchIntegrationTest {
    private static final String URL = "/api/v1/admin/users";
    private static final int CALLER_LEVEL = 700;

    private static final String NGUYENVANA = "nguyenvana@gmail.com";
    private static final String NGUYENVANB = "nguyenvanb@yahoo.com";
    private static final String TRANTHIC = "tranthic@gmail.com";
    private static final String A_B = "a_b@company.vn";
    private static final String ABC = "abc@company.vn";
    private static final String LEVAND = "levand@gmail.com";
    private static final Set<String> ALL6 = Set.of(NGUYENVANA, NGUYENVANB, TRANTHIC, A_B, ABC, LEVAND);
    private static final Set<String> NGUYEN = Set.of(NGUYENVANA, NGUYENVANB);
    private static final Set<String> GMAIL = Set.of(NGUYENVANA, TRANTHIC, LEVAND);

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PermissionsRepository permissionsRepository;
    @Autowired private JwtUtils jwtUtils;
    @Autowired private JwtEncoder jwtEncoder;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager em;

    private String tag;
    private Role callerRole, adminRole, userRole, guestRole, noPermRole;
    private User caller, noPermUser, roleLessUser;
    private String callerToken;

    @BeforeEach
    void seed() {
        Integer foreign = jdbc.queryForObject(
                "select count(*) from users u join roles r on r.roleid = u.role_id where r.level >= ?",
                Integer.class, CALLER_LEVEL);
        assertEquals(0, foreign, "pre-existing users at level >= " + CALLER_LEVEL + " break isolation");

        tag = UUID.randomUUID().toString().substring(0, 8);
        Permission userReadAll = permissionsRepository.findAll().stream()
                .filter(p -> "USER_READ_ALL".equals(p.getPermissionName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("USER_READ_ALL permission missing in dev DB"));

        callerRole = newRole("CALLER", CALLER_LEVEL, Set.of(userReadAll));
        adminRole = newRole("ADMIN", 701, Set.of());
        userRole = newRole("USER", 702, Set.of());
        guestRole = newRole("GUEST", 703, Set.of());
        // Below caller's level so the no-permission user is not visible in searches.
        noPermRole = newRole("NOPERM", 699, Set.of());

        caller = newUser("caller." + tag + "@itsearch.test", callerRole);
        noPermUser = newUser("noperm." + tag + "@itsearch.test", noPermRole);

        newUser(NGUYENVANA, adminRole);
        newUser(NGUYENVANB, userRole);
        newUser(TRANTHIC, userRole);
        newUser(A_B, userRole);
        newUser(ABC, userRole);
        newUser(LEVAND, guestRole);
        roleLessUser = newUser("norole." + tag + "@gmail.com", null);

        em.flush();
        callerToken = jwtUtils.createAccessToken(caller);
    }

    private Role newRole(String name, int level, Set<Permission> permissions) {
        Role role = new Role();
        role.setRoleName("IT_SEARCH_" + name + "_" + tag);
        role.setDescription("UserSearchIntegrationTest");
        role.setLevel(level);
        role.setActive(true);
        role.setIsDefault(false);
        role.setPermissions(new HashSet<>(permissions));
        return roleRepository.save(role);
    }

    private User newUser(String email, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setUserName(email.substring(0, email.indexOf('@')));
        user.setPassword("x");
        user.setRoleEntity(role);
        return userRepository.save(user);
    }

    // ---------- helpers ----------

    private MvcResult call(String url, String token, String... params) throws Exception {
        MockHttpServletRequestBuilder req = get(url);
        for (int i = 0; i < params.length; i += 2) {
            req.param(params[i], params[i + 1]);
        }
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mockMvc.perform(req).andReturn();
    }

    private MvcResult search(String... params) throws Exception {
        MvcResult r = call(URL, callerToken, params);
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        return r;
    }

    private static String body(MvcResult r) throws Exception {
        return r.getResponse().getContentAsString();
    }

    private static List<String> emails(MvcResult r) throws Exception {
        return JsonPath.read(body(r), "$.data.result[*].email");
    }

    private static Number meta(MvcResult r, String field) throws Exception {
        return JsonPath.read(body(r), "$.data.meta." + field);
    }

    private void assertSearch(Set<String> expected, String... params) throws Exception {
        MvcResult r = search(params);
        List<String> got = emails(r);
        assertEquals(expected, new HashSet<>(got), "params=" + Arrays.toString(params));
        assertEquals(expected.size(), got.size(), "duplicates in result: " + got);
        assertEquals(expected.size(), meta(r, "total").intValue(), "meta.total");
    }

    private String userRoleId() {
        return String.valueOf(userRole.getId());
    }

    // ---------- B. filter combinations ----------

    @Test @DisplayName("#4 no params -> all 6")
    void t04_noParams() throws Exception {
        assertSearch(ALL6);
    }

    @Test @DisplayName("#4b (deviation) role-less user is never returned (hierarchy inner join)")
    void t04b_roleLessHidden() throws Exception {
        MvcResult r = search("emailName", "norole." + tag);
        assertTrue(emails(r).isEmpty(), "role-less user must be hidden: " + emails(r));
        assertFalse(emails(search("size", "100")).contains(roleLessUser.getEmail()));
    }

    @Test @DisplayName("#5 emailName=nguyen")
    void t05_emailName() throws Exception {
        assertSearch(NGUYEN, "emailName", "nguyen");
    }

    @Test @DisplayName("#6 emailDomain=gmail.com")
    void t06_emailDomain() throws Exception {
        assertSearch(GMAIL, "emailDomain", "gmail.com");
    }

    @Test @DisplayName("#7 roleId=<USER>")
    void t07_roleId() throws Exception {
        assertSearch(Set.of(NGUYENVANB, TRANTHIC, A_B, ABC), "roleId", userRoleId());
    }

    @Test @DisplayName("#8 emailName=nguyen&emailDomain=gmail.com")
    void t08_nameDomain() throws Exception {
        assertSearch(Set.of(NGUYENVANA), "emailName", "nguyen", "emailDomain", "gmail.com");
    }

    @Test @DisplayName("#9 emailName=nguyen&roleId=<USER>")
    void t09_nameRole() throws Exception {
        assertSearch(Set.of(NGUYENVANB), "emailName", "nguyen", "roleId", userRoleId());
    }

    @Test @DisplayName("#10 emailDomain=gmail.com&roleId=<USER>")
    void t10_domainRole() throws Exception {
        assertSearch(Set.of(TRANTHIC), "emailDomain", "gmail.com", "roleId", userRoleId());
    }

    @Test @DisplayName("#11 emailName=nguyen&emailDomain=gmail.com&roleId=<USER> -> empty")
    void t11_allThree() throws Exception {
        assertSearch(Set.of(), "emailName", "nguyen", "emailDomain", "gmail.com", "roleId", userRoleId());
    }

    @Test @DisplayName("B1 emailDomain=@gmail.com -> same as #6")
    void b1_domainWithAt() throws Exception {
        assertSearch(GMAIL, "emailDomain", "@gmail.com");
    }

    @Test @DisplayName("B2 emailDomain=company.vn does not match hr@mail.company.vn")
    void b2_exactDomain() throws Exception {
        newUser("hr@mail.company.vn", userRole);
        em.flush();
        assertSearch(Set.of(A_B, ABC), "emailDomain", "company.vn");
        assertSearch(Set.of("hr@mail.company.vn"), "emailDomain", "mail.company.vn");
    }

    // ---------- C. input edge cases ----------

    @Test @DisplayName("#12 emailName= (empty) -> all 6")
    void t12_emptyName() throws Exception {
        assertSearch(ALL6, "emailName", "");
    }

    @Test @DisplayName("#13 emailName=whitespace -> all 6")
    void t13_blankName() throws Exception {
        assertSearch(ALL6, "emailName", "  ");
    }

    @Test @DisplayName("#14 emailDomain= (empty) -> all 6")
    void t14_emptyDomain() throws Exception {
        assertSearch(ALL6, "emailDomain", "");
    }

    @Test @DisplayName("#15 emailName=NGUYEN -> same as #5")
    void t15_upperName() throws Exception {
        assertSearch(NGUYEN, "emailName", "NGUYEN");
    }

    @Test @DisplayName("#16 emailName=' nguyen ' -> same as #5")
    void t16_paddedName() throws Exception {
        assertSearch(NGUYEN, "emailName", " nguyen ");
    }

    @Test @DisplayName("#17 emailDomain=Gmail.COM -> same as #6")
    void t17_upperDomain() throws Exception {
        assertSearch(GMAIL, "emailDomain", "Gmail.COM");
    }

    @Test @DisplayName("#18 emailDomain=' gmail.com ' -> same as #6")
    void t18_paddedDomain() throws Exception {
        assertSearch(GMAIL, "emailDomain", " gmail.com ");
    }

    @Test @DisplayName("#19 emailName=nguyenvana@gmail.com -> nguyenvana")
    void t19_fullEmail() throws Exception {
        assertSearch(Set.of(NGUYENVANA), "emailName", "nguyenvana@gmail.com");
    }

    @Test @DisplayName("#20 emailName=van -> nguyenvana, nguyenvanb, levand (contains, middle of the name)")
    void t20_middle() throws Exception {
        assertSearch(Set.of(NGUYENVANA, NGUYENVANB, LEVAND), "emailName", "van");
    }

    @Test @DisplayName("#20b emailName=vana -> nguyenvana (contains, end of the name)")
    void t20b_endOfName() throws Exception {
        assertSearch(Set.of(NGUYENVANA), "emailName", "vana");
    }

    @Test @DisplayName("#20c emailName=gmail -> empty (no '@' -> only the part before '@' is searched)")
    void t20c_domainTextNotMatched() throws Exception {
        assertSearch(Set.of(), "emailName", "gmail");
    }

    @Test @DisplayName("#20d emailName=a@gmail -> nguyenvana (with '@' -> full email searched)")
    void t20d_withAt() throws Exception {
        assertSearch(Set.of(NGUYENVANA), "emailName", "a@gmail");
    }

    @Test @DisplayName("#21 emailName=a_b -> a_b only (underscore escaped)")
    void t21_underscore() throws Exception {
        assertSearch(Set.of(A_B), "emailName", "a_b");
    }

    @Test @DisplayName("#22 emailName=a% -> empty (percent escaped)")
    void t22_percent() throws Exception {
        assertSearch(Set.of(), "emailName", "a%");
    }

    @Test @DisplayName("#23 emailDomain=abc.xyz -> empty, 200")
    void t23_unknownDomain() throws Exception {
        assertSearch(Set.of(), "emailDomain", "abc.xyz");
    }

    @Test @DisplayName("#24 roleId=999999 -> empty, 200")
    void t24_unknownRole() throws Exception {
        assertSearch(Set.of(), "roleId", "999999");
    }

    @Test @DisplayName("#25 roleId=abc -> 400 in RestResponse error format")
    void t25_roleIdNotNumber() throws Exception {
        mockMvc.perform(get(URL).param("roleId", "abc").header("Authorization", "Bearer " + callerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statuscode").value(400))
                .andExpect(jsonPath("$.message").value("Call API failed"))
                .andExpect(jsonPath("$.error").exists());
    }

    @Test @DisplayName("#25b roleId at or above caller's level -> 403 in RestResponse error format")
    void t25b_roleIdNotBelowCaller() throws Exception {
        for (Role r : List.of(callerRole, roleRepository.findAll().stream()
                .filter(x -> x.getLevel() < CALLER_LEVEL).findFirst().orElseThrow())) {
            mockMvc.perform(get(URL).param("roleId", String.valueOf(r.getId()))
                            .header("Authorization", "Bearer " + callerToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.statuscode").value(403))
                    .andExpect(jsonPath("$.message").value("Call API failed"))
                    .andExpect(jsonPath("$.error").value("You don't have permission to view users of this role"));
        }
    }

    @Test @DisplayName("#26 emailname=nguyen (wrong case) -> ignored, all 6")
    void t26_wrongParamCase() throws Exception {
        assertSearch(ALL6, "emailname", "nguyen");
    }

    // ---------- D. pagination & sorting (one-indexed page params) ----------

    @Test @DisplayName("#27 (adapted one-indexed) page=1&size=2 -> 2 items, total 6, totalPages 3")
    void t27_firstPage() throws Exception {
        MvcResult r = search("page", "1", "size", "2");
        assertEquals(2, emails(r).size());
        assertEquals(6, meta(r, "total").intValue());
        assertEquals(3, meta(r, "totalPages").intValue());
        assertEquals(1, meta(r, "current").intValue());
        assertEquals(2, meta(r, "pageSize").intValue());
    }

    @Test @DisplayName("#28 page=999 -> empty content, total 6")
    void t28_pageOutOfRange() throws Exception {
        MvcResult r = search("page", "999");
        assertTrue(emails(r).isEmpty(), emails(r).toString());
        assertEquals(6, meta(r, "total").intValue());
    }

    @Test @DisplayName("#29 size=100000 -> pageSize capped at 100")
    void t29_sizeCap() throws Exception {
        MvcResult r = search("size", "100000");
        assertEquals(100, meta(r, "pageSize").intValue());
        assertEquals(ALL6, new HashSet<>(emails(r)));
    }

    @Test @DisplayName("#30 emailDomain=gmail.com&sort=email,asc&size=2 -> levand, nguyenvana; total 3")
    void t30_sortAscPaged() throws Exception {
        MvcResult r = search("emailDomain", "gmail.com", "sort", "email,asc", "size", "2");
        assertEquals(List.of(LEVAND, NGUYENVANA), emails(r));
        assertEquals(3, meta(r, "total").intValue());
    }

    @Test @DisplayName("#31 emailDomain=gmail.com&sort=email,desc -> tranthic, nguyenvana, levand")
    void t31_sortDesc() throws Exception {
        MvcResult r = search("emailDomain", "gmail.com", "sort", "email,desc");
        assertEquals(List.of(TRANTHIC, NGUYENVANA, LEVAND), emails(r));
    }

    @Test @DisplayName("#32 (adapted one-indexed) roleId=<USER>&page=2&size=2&sort=email,asc -> nguyenvanb, tranthic; total 4")
    void t32_filterBeforePaging() throws Exception {
        MvcResult r = search("roleId", userRoleId(), "page", "2", "size", "2", "sort", "email,asc");
        assertEquals(List.of(NGUYENVANB, TRANTHIC), emails(r));
        assertEquals(4, meta(r, "total").intValue());
        assertEquals(2, meta(r, "totalPages").intValue());
        assertEquals(2, meta(r, "current").intValue());
    }

    @Test @DisplayName("#27b page=0 is treated as the first page (one-indexed)")
    void t27b_pageZero() throws Exception {
        MvcResult r = search("page", "0", "size", "2", "sort", "email,asc");
        assertEquals(List.of(A_B, ABC), emails(r));
        assertEquals(6, meta(r, "total").intValue());
    }

    // ---------- H. security (search; email-domains is Track A) ----------

    @Test @DisplayName("#48 no token -> 401")
    void t48_noToken() throws Exception {
        assertEquals(401, call(URL, null).getResponse().getStatus());
    }

    @Test @DisplayName("#49 invalid and expired token -> 401")
    void t49_badToken() throws Exception {
        String garbage = "not.a.jwt";
        assertEquals(401, call(URL, garbage).getResponse().getStatus());

        // Signed with the app's own key (JwtEncoder bean) but expired 1h ago.
        Instant past = Instant.now().minus(2, ChronoUnit.HOURS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(past)
                .expiresAt(past.plus(1, ChronoUnit.HOURS))
                .subject(caller.getEmail())
                .claim("user", Map.of("id", caller.getId(), "email", caller.getEmail(), "name", "caller"))
                .build();
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(JwtUtils.JWT_ALGORITHM).build(), claims)).getTokenValue();
        assertEquals(401, call(URL, expired).getResponse().getStatus());
    }

    @Test @DisplayName("#50 authenticated without USER_READ_ALL -> 403")
    void t50_noPermission() throws Exception {
        String token = jwtUtils.createAccessToken(noPermUser);
        assertEquals(403, call(URL, token).getResponse().getStatus());
    }

    @Test @DisplayName("#51 authenticated with USER_READ_ALL -> 200")
    void t51_withPermission() throws Exception {
        assertEquals(200, call(URL, callerToken).getResponse().getStatus());
    }
}
