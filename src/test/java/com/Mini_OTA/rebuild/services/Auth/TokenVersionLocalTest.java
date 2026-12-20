package com.Mini_OTA.rebuild.services.Auth;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.cache.AuthUserSnapshot;
import com.Mini_OTA.rebuild.cache.CacheBypass;
import com.Mini_OTA.rebuild.config.PasswordChangeRequiredFilter;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Unit view of the token_version feature (docs/modules/Oauth/JwtVersion.md):
// PasswordChangeRequiredFilter decisions, AuthUserSnapshot JSON shape, AuthCacheService treating a
// pre-tokenVersion Redis entry as a miss, and JwtUtils.getTokenVersion edge cases.
class TokenVersionLocalTest {
    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final long USER_ID = 101L;

    private static Jwt jwt(Object tokenVersion, boolean withClaim) {
        Jwt.Builder b = Jwt.withTokenValue("t")
                .header("alg", "HS512")
                .subject("u@miniota.com")
                .claim("user", Map.of("id", USER_ID))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(600));
        if (withClaim) {
            b.claim(JwtUtils.TOKEN_VERSION_CLAIM, tokenVersion);
        }
        return b.build();
    }

    // ------------------------------------------------------------------ filter

    @Nested
    class Filter {
        private AuthCacheService cache;
        private PasswordChangeRequiredFilter filter;

        @BeforeEach
        void setUp() {
            cache = mock(AuthCacheService.class);
            filter = new PasswordChangeRequiredFilter(cache, JSON);
        }

        @AfterEach
        void tearDown() {
            SecurityContextHolder.clearContext();
        }

        private void authenticate(Jwt jwt) {
            SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        }

        private record Result(MockHttpServletResponse response, MockFilterChain chain) {
            boolean passed() {
                return chain.getRequest() != null;
            }

            JsonNode body() throws Exception {
                return JSON.readTree(response.getContentAsString());
            }
        }

        private Result run(String method, String path) throws Exception {
            MockHttpServletRequest req = new MockHttpServletRequest(method, path);
            MockHttpServletResponse res = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();
            filter.doFilter(req, res, chain);
            return new Result(res, chain);
        }

        private void assertRevoked(Result r) throws Exception {
            assertFalse(r.passed(), "chain must not continue");
            assertEquals(401, r.response().getStatus());
            JsonNode b = r.body();
            assertEquals(401, b.get("statuscode").asInt());
            assertEquals("TOKEN_REVOKED", b.get("error").asText());
            assertTrue(b.has("message"));
            assertTrue(b.has("data") && b.get("data").isNull());
        }

        @Test
        void noAuthentication_passes() throws Exception {
            Result r = run("GET", "/api/v1/hotels");
            assertTrue(r.passed());
            verifyNoInteractions(cache);
        }

        @Test
        void nonJwtAuthentication_passes() throws Exception {
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("x", "y", List.of()));
            Result r = run("GET", "/api/v1/bookings");
            assertTrue(r.passed());
            verifyNoInteractions(cache);
        }

        @Test
        void versionMatches_passes() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, false, 3)));
            authenticate(jwt(3, true));
            Result r = run("GET", "/api/v1/bookings");
            assertTrue(r.passed());
            assertEquals(200, r.response().getStatus());
        }

        @Test
        void versionMatches_whenClaimDecodedAsLong_passes() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, false, 3)));
            authenticate(jwt(3L, true));
            assertTrue(run("GET", "/api/v1/bookings").passed());
        }

        @Test
        void versionMismatch_401TokenRevoked() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, false, 4)));
            authenticate(jwt(3, true));
            assertRevoked(run("GET", "/api/v1/bookings"));
        }

        @Test
        void versionMismatch_evenOnWhitelistedOrAllowedPath_401() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, true, 4)));
            authenticate(jwt(3, true));
            assertRevoked(run("GET", "/api/v1/auth/me"));
            assertRevoked(run("POST", "/api/v1/auth/logout"));
            assertRevoked(run("GET", "/api/v1/hotels"));
        }

        @Test
        void missingClaim_401TokenRevoked() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, false, 0)));
            authenticate(jwt(null, false));
            assertRevoked(run("GET", "/api/v1/bookings"));
        }

        @Test
        void nonIntegralClaim_401TokenRevoked() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, false, 0)));
            authenticate(jwt("0", true));
            assertRevoked(run("GET", "/api/v1/bookings"));
        }

        @Test
        void missingSnapshot_401TokenRevoked() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.empty());
            authenticate(jwt(0, true));
            assertRevoked(run("GET", "/api/v1/bookings"));
        }

        @Test
        void missingUserClaim_401TokenRevoked() throws Exception {
            Jwt noUser = Jwt.withTokenValue("t").header("alg", "HS512").subject("x")
                    .claim(JwtUtils.TOKEN_VERSION_CLAIM, 0).build();
            authenticate(noUser);
            assertRevoked(run("GET", "/api/v1/bookings"));
        }

        @Test
        void requirePasswordChange_nonAllowedPath_403() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, true, 1)));
            authenticate(jwt(1, true));
            for (String[] mp : new String[][]{
                    {"GET", "/api/v1/bookings"},
                    {"GET", "/api/v1/users/me"},
                    {"PUT", "/api/v1/users/me/password"},
                    {"GET", "/api/v1/auth/logout"},       // wrong method for an allowed path
                    {"POST", "/api/v1/auth/me"}}) {       // wrong method for an allowed path
                Result r = run(mp[0], mp[1]);
                assertFalse(r.passed(), mp[0] + " " + mp[1]);
                assertEquals(403, r.response().getStatus(), mp[0] + " " + mp[1]);
                JsonNode b = r.body();
                assertEquals(403, b.get("statuscode").asInt());
                assertEquals("PASSWORD_CHANGE_REQUIRED", b.get("error").asText());
                assertTrue(b.get("data").isNull());
            }
        }

        @Test
        void requirePasswordChange_allowedPaths_pass() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, true, 1)));
            authenticate(jwt(1, true));
            for (String[] mp : new String[][]{
                    {"POST", "/api/v1/users/me/password-change-session"},
                    {"POST", "/api/v1/users/me/password-change-forced"},
                    {"POST", "/api/v1/auth/logout"},
                    {"GET", "/api/v1/auth/me"}}) {
                assertTrue(run(mp[0], mp[1]).passed(), mp[0] + " " + mp[1]);
            }
        }

        @Test
        void requirePasswordChange_false_anyPathPasses() throws Exception {
            when(cache.getUser(USER_ID)).thenReturn(Optional.of(new AuthUserSnapshot(USER_ID, 2L, false, 1)));
            authenticate(jwt(1, true));
            assertTrue(run("PUT", "/api/v1/users/me/password").passed());
        }
    }

    // ------------------------------------------------------------------ snapshot + cache

    @Nested
    class Cache {
        private StringRedisTemplate redis;
        private ValueOperations<String, String> ops;
        private UserRepository userRepository;
        private CacheBypass bypass;
        private AuthCacheService service;

        @BeforeEach
        @SuppressWarnings("unchecked")
        void setUp() {
            RequestContextHolder.resetRequestAttributes();
            redis = mock(StringRedisTemplate.class);
            ops = mock(ValueOperations.class);
            when(redis.opsForValue()).thenReturn(ops);
            userRepository = mock(UserRepository.class);
            bypass = mock(CacheBypass.class);
            when(bypass.isOn()).thenReturn(false);
            service = new AuthCacheService(redis, JSON, userRepository, mock(PermissionsRepository.class), bypass,
                    Duration.ofMinutes(30));
        }

        @Test
        void snapshot_jsonRoundTrip_keepsTokenVersion() throws Exception {
            AuthUserSnapshot s = new AuthUserSnapshot(7L, 3L, true, 42);
            String json = JSON.writeValueAsString(s);
            JsonNode node = JSON.readTree(json);
            assertEquals(42, node.get("tokenVersion").asInt());
            assertEquals(7L, node.get("userId").asLong());
            assertEquals(3L, node.get("roleId").asLong());
            assertTrue(node.get("requirePasswordChange").asBoolean());
            assertEquals(s, JSON.readValue(json, AuthUserSnapshot.class));
        }

        @Test
        void hit_withTokenVersion_noDbRead() {
            when(ops.get("auth:user:7")).thenReturn("{\"userId\":7,\"roleId\":3,\"requirePasswordChange\":false,\"tokenVersion\":5}");
            Optional<AuthUserSnapshot> r = service.getUser(7L);
            assertEquals(Optional.of(new AuthUserSnapshot(7L, 3L, false, 5)), r);
            verify(userRepository, never()).findAuthSnapshot(any());
            verify(ops, never()).set(anyString(), anyString(), any(Duration.class));
        }

        @Test
        void oldEntryWithoutTokenVersion_isMiss_reloadedAndOverwritten() throws Exception {
            when(ops.get("auth:user:7")).thenReturn("{\"userId\":7,\"roleId\":3,\"requirePasswordChange\":false}");
            AuthUserSnapshot db = new AuthUserSnapshot(7L, 3L, false, 4);
            when(userRepository.findAuthSnapshot(7L)).thenReturn(Optional.of(db));

            assertEquals(Optional.of(db), service.getUser(7L));

            verify(userRepository).findAuthSnapshot(7L);
            var json = org.mockito.ArgumentCaptor.forClass(String.class);
            verify(ops).set(eq("auth:user:7"), json.capture(), eq(Duration.ofMinutes(30)));
            assertEquals(4, JSON.readTree(json.getValue()).get("tokenVersion").asInt());
        }

        @Test
        void entryWithNullOrNonIntegralTokenVersion_isMiss() {
            AuthUserSnapshot db = new AuthUserSnapshot(7L, 3L, false, 2);
            when(userRepository.findAuthSnapshot(7L)).thenReturn(Optional.of(db));
            for (String bad : List.of(
                    "{\"userId\":7,\"roleId\":3,\"requirePasswordChange\":false,\"tokenVersion\":null}",
                    "{\"userId\":7,\"roleId\":3,\"requirePasswordChange\":false,\"tokenVersion\":1.5}",
                    "{\"userId\":7,\"roleId\":3,\"requirePasswordChange\":false,\"tokenVersion\":\"1\"}",
                    "{\"roleId\":3,\"requirePasswordChange\":false,\"tokenVersion\":1}",
                    "not json",
                    "[]")) {
                reset(userRepository);
                when(userRepository.findAuthSnapshot(7L)).thenReturn(Optional.of(db));
                when(ops.get("auth:user:7")).thenReturn(bad);
                assertEquals(Optional.of(db), service.getUser(7L), bad);
                verify(userRepository).findAuthSnapshot(7L);
            }
        }

        @Test
        void miss_unknownUser_emptyAndNotCached() {
            when(ops.get("auth:user:9")).thenReturn(null);
            when(userRepository.findAuthSnapshot(9L)).thenReturn(Optional.empty());
            assertTrue(service.getUser(9L).isEmpty());
            verify(ops, never()).set(anyString(), anyString(), any(Duration.class));
        }

        @Test
        void redisDown_fallsBackToDb() {
            when(ops.get("auth:user:7")).thenThrow(new org.springframework.data.redis.RedisConnectionFailureException("down"));
            doThrow(new org.springframework.data.redis.RedisConnectionFailureException("down"))
                    .when(ops).set(anyString(), anyString(), any(Duration.class));
            AuthUserSnapshot db = new AuthUserSnapshot(7L, 3L, false, 6);
            when(userRepository.findAuthSnapshot(7L)).thenReturn(Optional.of(db));
            assertEquals(Optional.of(db), service.getUser(7L));
        }

        @Test
        void evictOutsideTransaction_deletesNow() {
            service.evictUser(7L);
            verify(redis).delete(List.of("auth:user:7"));
        }
    }

    // ------------------------------------------------------------------ JwtUtils.getTokenVersion

    @Nested
    class GetTokenVersion {
        @Test
        void nullJwt_null() {
            assertNull(JwtUtils.getTokenVersion(null));
        }

        @Test
        void missingClaim_null() {
            assertNull(JwtUtils.getTokenVersion(jwt(null, false)));
        }

        @Test
        void integerLongDouble_wholeNumbers() {
            assertEquals(0, JwtUtils.getTokenVersion(jwt(0, true)));
            assertEquals(3, JwtUtils.getTokenVersion(jwt(3, true)));
            assertEquals(3, JwtUtils.getTokenVersion(jwt(3L, true)));
            assertEquals(3, JwtUtils.getTokenVersion(jwt(3.0d, true)));
            assertEquals(Integer.MAX_VALUE, JwtUtils.getTokenVersion(jwt((long) Integer.MAX_VALUE, true)));
        }

        @Test
        void nonIntegral_orOutOfRange_orWrongType_null() {
            assertNull(JwtUtils.getTokenVersion(jwt(3.5d, true)));
            assertNull(JwtUtils.getTokenVersion(jwt(Integer.MAX_VALUE + 1L, true)));
            assertNull(JwtUtils.getTokenVersion(jwt("3", true)));
            assertNull(JwtUtils.getTokenVersion(jwt(true, true)));
        }

        @Test
        void claimName_isTokenVersion() {
            assertEquals("tokenVersion", JwtUtils.TOKEN_VERSION_CLAIM);
        }
    }
}
