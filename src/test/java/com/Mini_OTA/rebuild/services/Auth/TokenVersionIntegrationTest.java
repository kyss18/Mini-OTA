package com.Mini_OTA.rebuild.services.Auth;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.cache.AuthUserSnapshot;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.EmailService;
import com.Mini_OTA.rebuild.service.PasswordResetService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

// token_version feature, docs/modules/Oauth/JwtVersion.md + JwtVersionTestCase.md (A-F), end to end
// on the real MySQL + Redis. NOT @Transactional: the evictions fire after commit and every request
// must see the previous one's commit, so each test commits its own fixture and @AfterEach deletes it.
// Spec names -> real names: claim `ver` -> `tokenVersion`, Redis `user:auth:{id}` -> `auth:user:{id}`.
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TokenVersionIntegrationTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String EMAIL_PREFIX = "tvt.";
    private static final String ROLE_PREFIX = "TVT_";
    private static final String PASSWORD = "Passw0rd1";
    private static final String COOKIE = "refresh-token-Mini";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired PermissionsRepository permissionsRepository;
    @Autowired com.Mini_OTA.rebuild.repository.HotelRepository hotelRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired StringRedisTemplate stringRedis;
    @Autowired RedisTemplate<String, Object> redisTemplate;
    @Autowired JwtUtils jwtUtils;
    @Autowired JwtEncoder jwtEncoder;
    @Autowired PasswordResetService passwordResetService;
    @Value("${app.frontend.reset-password-url}") String resetPasswordUrl;

    @MockitoBean EmailService emailService;

    private String tag;
    private int seq;
    private final List<Long> roleIds = new ArrayList<>();
    private final List<Long> userIds = new ArrayList<>();
    private final List<Long> hotelIds = new ArrayList<>();
    private Role adminRole, userRole, otherRole;
    private User admin, alice, bob, carol;

    // ------------------------------------------------------------------ fixture

    @BeforeEach
    void setUp() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        seq = 0;
        tx().executeWithoutResult(s -> {
            adminRole = newRole("ADMIN", 2, "USER_UPDATE_ALL", "ROLE_ASSIGN_PERMISSION", "USER_UPDATE_OWN");
            userRole = newRole("USER", 10, "USER_UPDATE_OWN", "USER_READ_OWN");
            otherRole = newRole("OTHER", 11, "USER_UPDATE_OWN");
            admin = newUser(adminRole);
            alice = newUser(userRole);
            bob = newUser(userRole);
            carol = newUser(otherRole);
        });
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        tx().executeWithoutResult(s -> {
            jdbc.update("DELETE FROM users WHERE email LIKE ?", EMAIL_PREFIX + tag + ".%");
            if (!userIds.isEmpty()) {
                jdbc.update("DELETE FROM users WHERE id IN (" + in(userIds) + ")");
            }
            if (!roleIds.isEmpty()) {
                jdbc.update("DELETE FROM users WHERE role_id IN (" + in(roleIds) + ")");
                jdbc.update("DELETE FROM role_permissions WHERE roleid IN (" + in(roleIds) + ")");
                jdbc.update("DELETE FROM roles WHERE roleid IN (" + in(roleIds) + ")");
            }
            if (!hotelIds.isEmpty()) {
                jdbc.update("DELETE FROM hotels WHERE id IN (" + in(hotelIds) + ")");
            }
        });
        List<String> keys = new ArrayList<>();
        userIds.forEach(id -> {
            keys.add("auth:user:" + id);
            keys.add("password-reset-user:" + id);
            keys.add("passwordChangeRequireUser:" + id);
        });
        roleIds.forEach(id -> keys.add("auth:role:" + id));
        stringRedis.delete(keys);
        userIds.clear();
        roleIds.clear();
        hotelIds.clear();
    }

    private TransactionTemplate tx() {
        return new TransactionTemplate(transactionManager);
    }

    private static String in(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private Role newRole(String name, int level, String... permissionNames) {
        Map<String, Permission> byName = permissionsRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getPermissionName, p -> p));
        Set<Permission> perms = new HashSet<>();
        for (String n : permissionNames) {
            Permission p = byName.get(n);
            if (p == null) throw new IllegalStateException("Permission not seeded: " + n);
            perms.add(p);
        }
        Role role = new Role();
        role.setRoleName(ROLE_PREFIX + name + "_" + tag);
        role.setLevel(level);
        role.setActive(true);
        role.setIsDefault(false);
        role.setDescription("TokenVersion test fixture");
        role.setPermissions(perms);
        Role saved = roleRepository.save(role);
        roleIds.add(saved.getId());
        return saved;
    }

    private User newUser(Role role) {
        seq++;
        User user = new User();
        user.setEmail(EMAIL_PREFIX + tag + "." + seq + "@miniota.com");
        user.setFullName("TokenVersion User " + seq);
        user.setPhone("0900000000");
        user.setUserName("tvt_" + tag + "_" + seq);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setRoleEntity(role);
        User saved = userRepository.save(user);
        userIds.add(saved.getId());
        return saved;
    }

    // ------------------------------------------------------------------ DB / Redis state

    private int dbVersion(User u) {
        return jdbc.queryForObject("SELECT token_version FROM users WHERE id = ?", Integer.class, u.getId());
    }

    private boolean dbRequireChange(User u) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT require_password_change FROM users WHERE id = ?", Boolean.class, u.getId()));
    }

    private String dbRefreshHash(User u) {
        return jdbc.queryForObject("SELECT refresh_token FROM users WHERE id = ?", String.class, u.getId());
    }

    private String redisUser(User u) {
        return stringRedis.opsForValue().get("auth:user:" + u.getId());
    }

    private void bumpCommitted(User u) {
        tx().executeWithoutResult(s -> userRepository.incrementTokenVersion(u.getId()));
    }

    // ------------------------------------------------------------------ HTTP

    record Resp(int status, JsonNode body, String raw, MvcResult result) {
        JsonNode data() {
            return body.get("data");
        }

        String error() {
            return body == null || body.get("error") == null ? null : body.get("error").asText();
        }

        @Override
        public String toString() {
            return status + " " + raw;
        }
    }

    record Login(String access, String refresh) {
    }

    private Resp perform(MockHttpServletRequestBuilder req) throws Exception {
        MvcResult r = mockMvc.perform(req.characterEncoding(StandardCharsets.UTF_8)).andReturn();
        String raw = r.getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode body = null;
        if (!raw.isBlank()) {
            try {
                body = JSON.readTree(raw);
            } catch (Exception ignored) {
            }
        }
        return new Resp(r.getResponse().getStatus(), body, raw, r);
    }

    private Resp call(HttpMethod method, String url, String accessToken, Object body) throws Exception {
        MockHttpServletRequestBuilder req = request(method, url);
        if (accessToken != null) {
            req.header("Authorization", "Bearer " + accessToken);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(JSON.writeValueAsString(body));
        }
        return perform(req);
    }

    private Login login(User u) throws Exception {
        return login(u.getEmail(), PASSWORD);
    }

    private Login login(String email, String password) throws Exception {
        Resp r = call(HttpMethod.POST, "/api/v1/auth/login", null, Map.of("email", email, "password", password));
        assertEquals(200, r.status(), r.toString());
        Cookie c = r.result().getResponse().getCookie(COOKIE);
        assertNotNull(c, "login sets the refresh cookie");
        return new Login(r.data().get("access_token").asText(), c.getValue());
    }

    private Resp refresh(String refreshToken) throws Exception {
        MockHttpServletRequestBuilder req = request(HttpMethod.POST, "/api/v1/auth/refresh");
        if (refreshToken != null) {
            req.cookie(new Cookie(COOKIE, refreshToken));
        }
        return perform(req);
    }

    private Resp me(String access) throws Exception {
        return call(HttpMethod.GET, "/api/v1/auth/me", access, null);
    }

    private static JsonNode claims(String token) throws Exception {
        String payload = token.split("\\.")[1];
        return JSON.readTree(Base64.getUrlDecoder().decode(payload));
    }

    private static int tokenVersionOf(String token) throws Exception {
        JsonNode v = claims(token).get(JwtUtils.TOKEN_VERSION_CLAIM);
        assertNotNull(v, "token has a tokenVersion claim");
        return v.asInt();
    }

    private static void assertRevoked(Resp r) {
        assertEquals(401, r.status(), r.toString());
        assertEquals(401, r.body().get("statuscode").asInt(), r.toString());
        assertEquals("TOKEN_REVOKED", r.error(), r.toString());
    }

    private static void loginAs(User user) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS512")
                .subject(user.getEmail())
                .claim("user", Map.of("id", user.getId()))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }

    // Raw token from the e-mail link the (mocked) EmailService was asked to send.
    private String lastResetToken(User u) throws Exception {
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(emailService, org.mockito.Mockito.atLeastOnce())
                .sendPasswordResetEmail(eq(u.getEmail()), link.capture(), anyLong());
        String l = link.getValue();
        assertTrue(l.startsWith(resetPasswordUrl), l);
        return l.substring(resetPasswordUrl.length());
    }

    // ================================================================== repository

    @Test
    void findAuthSnapshot_returnsTokenVersion() {
        bumpCommitted(alice);
        bumpCommitted(alice);
        AuthUserSnapshot s = userRepository.findAuthSnapshot(alice.getId()).orElseThrow();
        assertEquals(alice.getId(), s.userId());
        assertEquals(userRole.getId(), s.roleId());
        assertFalse(s.requirePasswordChange());
        assertEquals(2, s.tokenVersion());
        assertEquals(2, dbVersion(alice));
    }

    @Test
    void newUser_startsAtZero() {
        assertEquals(0, dbVersion(alice));
        assertEquals(0, userRepository.findAuthSnapshot(alice.getId()).orElseThrow().tokenVersion());
    }

    // ================================================================== A. login & normal use

    @Test
    void A1_A2_login_tokenCarriesDbVersion_noBump_redisHasTokenVersion() throws Exception {
        bumpCommitted(alice);
        bumpCommitted(alice);
        Login l = login(alice);
        assertEquals(2, tokenVersionOf(l.access()));
        assertEquals(2, tokenVersionOf(l.refresh()));
        assertEquals(2, dbVersion(alice), "login does not bump");

        assertEquals(200, me(l.access()).status());
        String cached = redisUser(alice);
        assertNotNull(cached, "auth:user:{id} written on first request");
        assertEquals(2, JSON.readTree(cached).get("tokenVersion").asInt());
        assertEquals(2, dbVersion(alice));
    }

    @Test
    void A3_secondDeviceLogin_versionUnchanged_bothTokensWork() throws Exception {
        Login t1 = login(alice);
        Login t2 = login(alice);
        assertEquals(0, dbVersion(alice));
        assertEquals(200, me(t1.access()).status());
        assertEquals(200, me(t2.access()).status());
    }

    @Test
    void A4_tokenWithoutTokenVersionClaim_401() throws Exception {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .subject(alice.getEmail())
                .claim("user", Map.of("id", alice.getId(), "email", alice.getEmail(), "name", alice.getUserName()))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS512).build(), claims)).getTokenValue();
        assertRevoked(me(token));
        assertRevoked(call(HttpMethod.GET, "/api/v1/users/me", token, null));
    }

    @Test
    void bumpedVersion_oldAccessToken_401OnProtectedEndpoint_newLoginWorks() throws Exception {
        Login old = login(alice);
        assertEquals(200, me(old.access()).status());
        bumpCommitted(alice);
        stringRedis.delete("auth:user:" + alice.getId()); // bulk repo update does not evict by itself
        assertRevoked(call(HttpMethod.GET, "/api/v1/admin/users", old.access(), null));
        assertRevoked(me(old.access()));

        Login fresh = login(alice);
        assertEquals(1, tokenVersionOf(fresh.access()));
        assertEquals(200, me(fresh.access()).status());
    }

    // ================================================================== refresh

    @Test
    void refresh_valid_200_noBump_newAccessTokenCarriesDbVersion() throws Exception {
        bumpCommitted(alice);
        Login l = login(alice);
        Resp r = refresh(l.refresh());
        assertEquals(200, r.status(), r.toString());
        String access = r.data().get("access_token").asText();
        assertEquals(dbVersion(alice), tokenVersionOf(access));
        assertEquals(1, dbVersion(alice), "refresh does not bump");
        Cookie c = r.result().getResponse().getCookie(COOKIE);
        assertNotNull(c);
        assertEquals(1, tokenVersionOf(c.getValue()));
        assertEquals(200, me(access).status());
    }

    @Test
    void refresh_staleTokenVersion_401() throws Exception {
        Login l = login(alice);
        bumpCommitted(alice); // stored hash still matches, only the version differs
        Resp r = refresh(l.refresh());
        assertRevoked(r);
        assertEquals(1, dbVersion(alice));
    }

    @Test
    void refresh_hashNotInDb_401() throws Exception {
        // Properly signed, right subject and tokenVersion, but its hash is not users.refresh_token
        // (two logins in the same second would mint byte-identical tokens, so build one by hand).
        login(alice);
        Instant now = Instant.now().minusSeconds(30);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .subject(alice.getEmail())
                .claim("user", Map.of("id", alice.getId(), "email", alice.getEmail(), "name", alice.getUserName()))
                .claim(JwtUtils.TOKEN_VERSION_CLAIM, 0)
                .build();
        String notStored = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS512).build(), claims)).getTokenValue();
        assertRevoked(refresh(notStored));
        assertEquals(0, dbVersion(alice));
    }

    @Test
    void refresh_garbageCookie_401_missingCookie_400() throws Exception {
        assertRevoked(refresh("not.a.jwt"));
        Resp missing = refresh(null);
        assertEquals(400, missing.status(), missing.toString());
    }

    // ================================================================== B. logout (#7)

    @Test
    void B_logout_bumps_evicts_revokesAllDevices_refresh401_reloginWorks() throws Exception {
        Login t1 = login(alice);
        Login t2 = login(alice);
        assertEquals(200, me(t1.access()).status());
        assertNotNull(redisUser(alice));

        Resp out = call(HttpMethod.POST, "/api/v1/auth/logout", t1.access(), null);
        assertEquals(200, out.status(), out.toString());
        assertEquals(1, dbVersion(alice), "B1 +1");
        assertNull(dbRefreshHash(alice));
        assertNull(redisUser(alice), "B1 auth:user evicted after commit");

        assertRevoked(me(t1.access()));             // B2
        assertRevoked(me(t2.access()));             // B3
        assertRevoked(refresh(t2.refresh()));       // B4

        Login again = login(alice);                 // B5
        assertEquals(1, tokenVersionOf(again.access()));
        assertEquals(200, me(again.access()).status());
        assertEquals(1, dbVersion(alice));
    }

    @Test
    void logout_twice_sameToken_secondIs401_noExtraBump() throws Exception {
        Login t = login(alice);
        assertEquals(200, call(HttpMethod.POST, "/api/v1/auth/logout", t.access(), null).status());
        assertRevoked(call(HttpMethod.POST, "/api/v1/auth/logout", t.access(), null));
        assertEquals(1, dbVersion(alice));
    }

    // ================================================================== C. role change (#8), hotel (#10), admin password

    @Test
    void C_adminChangesRole_bumps_evicts_oldToken401_reloginHasNewRole() throws Exception {
        Login user = login(alice);
        assertEquals(200, me(user.access()).status());
        assertNotNull(redisUser(alice), "setup: cache populated");
        Login adm = login(admin);

        Map<String, Object> body = new HashMap<>();
        body.put("roleId", otherRole.getId());
        Resp r = call(HttpMethod.PUT, "/api/v1/admin/users/" + alice.getId(), adm.access(), body);
        assertEquals(200, r.status(), r.toString());

        assertEquals(1, dbVersion(alice), "C1 +1");
        assertNull(redisUser(alice), "C1 evicted");
        assertRevoked(me(user.access()));           // C2

        Login again = login(alice);                 // C3
        Resp meAgain = me(again.access());
        assertEquals(200, meAgain.status());
        assertEquals(otherRole.getId(), meAgain.data().get("role").get("id").asLong(), meAgain.toString());
    }

    @Test
    void adminChangesHotel_bumps() throws Exception {
        Long hotelId = tx().execute(s -> {
            com.Mini_OTA.rebuild.domain.Hotel h = new com.Mini_OTA.rebuild.domain.Hotel();
            h.setName("TVT_Hotel_" + tag);
            return hotelRepository.save(h).getId();
        });
        hotelIds.add(hotelId);
        Login user = login(alice);
        Login adm = login(admin);
        Resp r = call(HttpMethod.PUT, "/api/v1/admin/users/" + alice.getId(), adm.access(),
                Map.of("hotelId", hotelId));
        assertEquals(200, r.status(), r.toString());
        assertEquals(1, dbVersion(alice));
        assertRevoked(me(user.access()));
    }

    @Test
    void adminChangesPassword_bumps_adminChangesNameOnly_noBump() throws Exception {
        Login user = login(alice);
        Login adm = login(admin);

        Resp name = call(HttpMethod.PUT, "/api/v1/admin/users/" + alice.getId(), adm.access(),
                Map.of("fullName", "Renamed " + tag, "phone", "0911111111"));
        assertEquals(200, name.status(), name.toString());
        assertEquals(0, dbVersion(alice), "profile edit by admin: no bump");
        assertEquals(200, me(user.access()).status());

        Resp same = call(HttpMethod.PUT, "/api/v1/admin/users/" + alice.getId(), adm.access(),
                Map.of("password", PASSWORD));
        assertEquals(400, same.status(), "same password = nothing changed: " + same);
        assertEquals(0, dbVersion(alice));

        Resp pw = call(HttpMethod.PUT, "/api/v1/admin/users/" + alice.getId(), adm.access(),
                Map.of("password", "NewPassw0rd9"));
        assertEquals(200, pw.status(), pw.toString());
        assertEquals(1, dbVersion(alice));
        assertRevoked(me(user.access()));
    }

    // ================================================================== C5. role permissions edited (#11)

    @Test
    void C5_replaceRolePermissions_bumpsEveryUserOfThatRoleOnly() throws Exception {
        Login a = login(alice);
        Login b = login(bob);
        Login c = login(carol);
        Login adm = login(admin);
        assertEquals(200, me(a.access()).status());
        assertEquals(200, me(b.access()).status());
        assertNotNull(redisUser(alice));

        Long readId = permissionsRepository.findAll().stream()
                .filter(p -> "USER_UPDATE_OWN".equals(p.getPermissionName())).findFirst().orElseThrow().getId();
        Resp r = call(HttpMethod.PUT, "/api/v1/roles/" + userRole.getId() + "/permissions", adm.access(),
                Map.of("permissionIds", List.of(readId)));
        assertEquals(200, r.status(), r.toString());

        assertEquals(1, dbVersion(alice));
        assertEquals(1, dbVersion(bob));
        assertEquals(0, dbVersion(carol), "other role untouched");
        assertEquals(0, dbVersion(admin));
        assertNull(redisUser(alice));
        assertNull(redisUser(bob));

        assertRevoked(me(a.access()));
        assertRevoked(me(b.access()));
        assertEquals(200, me(c.access()).status());
        assertEquals(200, me(adm.access()).status());
    }

    // ================================================================== D. forced change (#3, #4)

    @Test
    void D_requirePasswordChange_bumps_then403_allowedPaths_thenForcedChangeBumpsAgain() throws Exception {
        Login before = login(alice);
        assertEquals(200, me(before.access()).status());
        Login adm = login(admin);

        Resp req = call(HttpMethod.POST, "/api/v1/users/password-change-requirement", adm.access(),
                Map.of("userIds", List.of(alice.getId())));
        assertEquals(200, req.status(), req.toString());
        assertEquals(1, dbVersion(alice), "#3 +1");
        assertTrue(dbRequireChange(alice));
        assertNull(redisUser(alice), "D1 evicted");
        assertRevoked(me(before.access()));         // D2

        Login flagged = login(alice);               // still the same password (no temp password here)
        assertEquals(1, tokenVersionOf(flagged.access()));
        Resp blocked = call(HttpMethod.GET, "/api/v1/users/me", flagged.access(), null);  // D5
        assertEquals(403, blocked.status(), blocked.toString());
        assertEquals("PASSWORD_CHANGE_REQUIRED", blocked.error());
        assertEquals(403, blocked.body().get("statuscode").asInt());
        assertEquals(200, me(flagged.access()).status(), "D6 GET /auth/me allowed");

        Resp session = call(HttpMethod.POST, "/api/v1/users/me/password-change-session", flagged.access(), null);
        assertEquals(200, session.status(), session.toString());
        String sessionId = session.data().get("sessionId").asText();

        Resp changed = call(HttpMethod.POST, "/api/v1/users/me/password-change-forced", flagged.access(),
                Map.of("sessionId", sessionId, "newPassword", "Forced0Pass"));
        assertEquals(200, changed.status(), changed.toString());
        assertEquals(2, dbVersion(alice), "#4 +1");
        assertFalse(dbRequireChange(alice));
        assertNull(dbRefreshHash(alice));
        assertNull(redisUser(alice));
        assertRevoked(me(flagged.access()));

        Login after = login(alice.getEmail(), "Forced0Pass");
        assertEquals(2, tokenVersionOf(after.access()));
        assertEquals(200, call(HttpMethod.GET, "/api/v1/users/me", after.access(), null).status());
    }

    @Test
    void D6_logoutAllowedWhileFlagged() throws Exception {
        Login adm = login(admin);
        assertEquals(200, call(HttpMethod.POST, "/api/v1/users/password-change-requirement", adm.access(),
                Map.of("userIds", List.of(alice.getId()))).status());
        Login flagged = login(alice);
        Resp out = call(HttpMethod.POST, "/api/v1/auth/logout", flagged.access(), null);
        assertEquals(200, out.status(), out.toString());
        assertEquals(2, dbVersion(alice));
    }

    // ================================================================== E. change password (#5, #6)

    @Test
    void E_putMePassword_realChangeBumps_samePasswordNoBump() throws Exception {
        Login l = login(alice);
        Map<String, Object> body = new HashMap<>();
        body.put("id", alice.getId());
        body.put("fullName", alice.getFullName());
        body.put("username", alice.getUserName());
        body.put("email", alice.getEmail());
        body.put("phone", "0900000000");
        body.put("password", PASSWORD);

        Resp same = call(HttpMethod.PUT, "/api/v1/users/me/password", l.access(), body);
        assertEquals(200, same.status(), same.toString());
        assertEquals(0, dbVersion(alice), "same password re-sent: no bump");
        assertEquals(200, me(l.access()).status());

        body.put("password", "Changed1Pass");
        Resp changed = call(HttpMethod.PUT, "/api/v1/users/me/password", l.access(), body);
        assertEquals(200, changed.status(), changed.toString());
        assertEquals(1, dbVersion(alice), "#5 +1");
        assertNull(redisUser(alice));
        assertRevoked(me(l.access()));                       // E2
        Login fresh = login(alice.getEmail(), "Changed1Pass");
        assertEquals(200, me(fresh.access()).status());     // E3
    }

    @Test
    void E_changePasswordLink_wrongOld400_sameAsOld400_correct200Bumps() throws Exception {
        Login l = login(alice);
        loginAs(alice);
        passwordResetService.requestPasswordChange();
        SecurityContextHolder.clearContext();
        String token = lastResetToken(alice);

        Resp wrongOld = call(HttpMethod.POST, "/api/v1/users/me/password-change", null,
                Map.of("token", token, "oldPassword", "WrongOld99", "newPassword", "Brand9New"));
        assertEquals(400, wrongOld.status(), wrongOld.toString());           // E4
        assertEquals(0, dbVersion(alice), "E4 version unchanged");

        Resp sameAsOld = call(HttpMethod.POST, "/api/v1/users/me/password-change", null,
                Map.of("token", token, "oldPassword", PASSWORD, "newPassword", PASSWORD));
        assertEquals(400, sameAsOld.status(), sameAsOld.toString());         // E5
        assertEquals(0, dbVersion(alice));
        assertEquals(200, me(l.access()).status());

        Resp ok = call(HttpMethod.POST, "/api/v1/users/me/password-change", null,
                Map.of("token", token, "oldPassword", PASSWORD, "newPassword", "Brand9New"));
        assertEquals(200, ok.status(), ok.toString());                       // E1
        assertEquals(1, dbVersion(alice));
        assertFalse(dbRequireChange(alice));
        assertRevoked(me(l.access()));                                       // E2
        assertEquals(200, me(login(alice.getEmail(), "Brand9New").access()).status()); // E3
    }

    @Test
    void forgotPasswordLink_changeBumps() throws Exception {
        Login l = login(alice);
        passwordResetService.forgotPassword(alice.getEmail());
        String token = lastResetToken(alice);
        Resp ok = call(HttpMethod.POST, "/api/v1/users/me/password-change", null,
                Map.of("token", token, "newPassword", "Forgot1Pass"));
        assertEquals(200, ok.status(), ok.toString());
        assertEquals(1, dbVersion(alice), "#6 +1");
        assertRevoked(me(l.access()));
        assertRevoked(refresh(l.refresh()));
    }

    // ================================================================== not bumped

    @Test
    void profileEdit_updateOwn_noBump_tokenStillValid() throws Exception {
        Login l = login(alice);
        Map<String, Object> body = new HashMap<>();
        body.put("password", PASSWORD);
        body.put("fullName", "Edited " + tag);
        body.put("phone", "0912345678");
        Resp r = call(HttpMethod.PUT, "/api/v1/users/me/local", l.access(), body);
        assertEquals(200, r.status(), r.toString());
        assertEquals(0, dbVersion(alice));
        assertEquals(200, me(l.access()).status());
        assertEquals(200, refresh(l.refresh()).status());
        assertEquals(0, dbVersion(alice));
    }

    // ================================================================== F. Redis

    @Test
    void F1_redisKeyDeleted_requestStillWorks_keyWrittenBack() throws Exception {
        Login l = login(alice);
        assertEquals(200, me(l.access()).status());
        stringRedis.delete("auth:user:" + alice.getId());
        assertEquals(200, me(l.access()).status());
        String cached = redisUser(alice);
        assertNotNull(cached);
        assertEquals(0, JSON.readTree(cached).get("tokenVersion").asInt());
    }

    @Test
    void F5_legacyRedisEntryWithoutTokenVersion_reloaded_notTreatedAsZero() throws Exception {
        bumpCommitted(alice);
        Login l = login(alice); // tokenVersion 1
        stringRedis.opsForValue().set("auth:user:" + alice.getId(),
                "{\"userId\":" + alice.getId() + ",\"roleId\":" + userRole.getId() + ",\"requirePasswordChange\":false}");
        assertEquals(200, me(l.access()).status(), "legacy entry is a miss, reloaded from DB");
        assertEquals(1, JSON.readTree(redisUser(alice)).get("tokenVersion").asInt(), "entry overwritten");

        // and a token at version 0 is NOT accepted because of a legacy entry
        stringRedis.opsForValue().set("auth:user:" + alice.getId(),
                "{\"userId\":" + alice.getId() + ",\"roleId\":" + userRole.getId() + ",\"requirePasswordChange\":false}");
        String v0 = jwtUtils.createAccessToken(userRepository.findById(alice.getId()).map(u -> {
            u.setTokenVersion(0);
            return u;
        }).orElseThrow());
        assertRevoked(me(v0));
    }
}
