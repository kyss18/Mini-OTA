package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.User;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// CrudServicesTest.md §4 — UserService, /api/v1/users, /api/v1/admin/users.
// `admin` holds every permission (USER_CREATE, USER_UPDATE_ALL, USER_DELETE, USER_READ_ALL);
// `customer` only USER_READ_OWN / USER_UPDATE_OWN.
@Tag("mysql")
class UserCrudTest extends CrudFixture {

    private Map<String, Object> signUp(String email) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("fullName", "Sign Up");
        m.put("username", "crudit_signup_" + tag);
        m.put("email", email);
        m.put("password", "secret123");
        m.put("phone", "0912345678");
        return m;
    }

    private Map<String, Object> updateBody(User target, String password) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", target.getId());
        m.put("fullName", "Updated Name");
        m.put("username", target.getUserName());
        m.put("email", target.getEmail());
        m.put("phone", "0987654321");
        if (password != null) m.put("password", password);
        return m;
    }

    private Long defaultRoleId() {
        List<Long> ids = jdbc.queryForList("SELECT roleid FROM roles WHERE is_default = 1", Long.class);
        assertEquals(1, ids.size(), "exactly one default role expected: " + ids);
        return ids.get(0);
    }

    private String passwordHash(Long userId) {
        return jdbc.queryForObject("SELECT password FROM users WHERE id = ?", String.class, userId);
    }

    private long tokenVersion(Long userId) {
        return count("SELECT token_version FROM users WHERE id = ?", userId);
    }

    private long usersWithEmail(String email) {
        return count("SELECT COUNT(*) FROM users WHERE email = ?", email);
    }

    // ------------------------------------------------------------------ create

    @Test
    void US_01_signUp_passwordHashed_defaultRole_noPasswordInResponse() throws Exception {
        String email = nextEmail();
        Resp r = post("/api/v1/users", null, signUp(email));
        assertStatus(200, r);
        assertNull(r.data().get("password"), "password must not be exposed: " + r);
        assertFalse(r.raw().contains("secret123"));
        Long id = r.data().get("id").asLong();
        String hash = passwordHash(id);
        assertNotEquals("secret123", hash);
        assertTrue(passwordEncoder.matches("secret123", hash));
        assertEquals(defaultRoleId(), count("SELECT role_id FROM users WHERE id = ?", id));
    }

    @Test
    void US_02_emailExists_returns400() throws Exception {
        Resp r = post("/api/v1/users", null, signUp(customer.getEmail()));
        assertError(400, "Email already exists", r);
        assertEquals(1, usersWithEmail(customer.getEmail()));
    }

    @Test
    void US_03_bodyWithOtherRole_stillDefaultRole() throws Exception {
        String email = nextEmail();
        Map<String, Object> b = signUp(email);
        b.put("roleId", adminRole.getId());
        b.put("role", Map.of("id", adminRole.getId()));
        b.put("roleEntity", Map.of("id", adminRole.getId()));
        Resp r = post("/api/v1/users", null, b);
        assertStatus(200, r);
        assertEquals(defaultRoleId(), count("SELECT role_id FROM users WHERE email = ?", email));
    }

    @Test
    void US_04_noDefaultRole_error_nothingWritten() throws Exception {
        List<Long> defaults = jdbc.queryForList("SELECT roleid FROM roles WHERE is_default = 1", Long.class);
        String email = nextEmail();
        try {
            jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");
            Resp r = post("/api/v1/users", null, signUp(email));
            // status from code: Confict("No default role is configured") -> 409
            assertError(409, "No default role is configured", r);
            assertEquals(0, usersWithEmail(email));
        } finally {
            for (Long id : defaults) {
                jdbc.update("UPDATE roles SET is_default = 1 WHERE roleid = ?", id);
            }
        }
    }

    @Test
    void US_05_hotelIdWithUserCreate_succeeds() throws Exception {
        String email = nextEmail();
        Map<String, Object> b = signUp(email);
        b.put("hotelId", hotelA.getId());
        Resp r = post("/api/v1/users", admin, b);
        assertStatus(200, r);
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM users WHERE email = ?", email));
    }

    @Test
    void US_06_hotelIdWithoutPermission_returns403() throws Exception {
        String email = nextEmail();
        Map<String, Object> b = signUp(email);
        b.put("hotelId", hotelA.getId());
        assertStatus(403, post("/api/v1/users", null, b));
        assertStatus(403, post("/api/v1/users", customer, b));
        assertEquals(0, usersWithEmail(email));
    }

    @Test
    void US_07_hotelIdZero_returns400() throws Exception {
        String email = nextEmail();
        Map<String, Object> b = signUp(email);
        b.put("hotelId", 0);
        assertError(400, "system hotel", post("/api/v1/users", admin, b));
        assertEquals(0, usersWithEmail(email));
    }

    @Test
    void US_08_unknownHotelId_returns400() throws Exception {
        String email = nextEmail();
        Map<String, Object> b = signUp(email);
        b.put("hotelId", 987_654_321L);
        assertError(400, "Hotel not found", post("/api/v1/users", admin, b));
        assertEquals(0, usersWithEmail(email));
    }

    @Test
    void US_09_createResponse_hasHotelIdRoleIdRoleName() throws Exception {
        String email = nextEmail();
        Map<String, Object> b = signUp(email);
        b.put("hotelId", hotelB.getId());
        Resp r = post("/api/v1/users", admin, b);
        assertStatus(200, r);
        assertEquals(hotelB.getId(), r.data().get("hotelId").asLong());
        assertEquals(defaultRoleId(), r.data().get("roleId").asLong());
        assertTrue(r.data().get("roleName").isTextual());
        assertFalse(r.data().get("roleName").asText().isBlank());
    }

    // ------------------------------------------------------------------ update

    @Test
    void US_10_selfUpdate_succeeds() throws Exception {
        Resp r = put("/api/v1/users/me/oauth", customer, updateBody(customer, null));
        assertStatus(200, r);
        assertEquals("Updated Name", jdbc.queryForObject("SELECT full_name FROM users WHERE id = ?", String.class, customer.getId()));
    }

    @Test
    void US_11_updateOtherWithoutUpdateAll_returns403() throws Exception {
        User other = newUser(customerRole, null);
        assertStatus(403, put("/api/v1/users/me/oauth", customer, updateBody(other, null)));
        assertNotEquals("Updated Name", jdbc.queryForObject("SELECT full_name FROM users WHERE id = ?", String.class, other.getId()));
    }

    @Test
    void US_12_updateOtherWithUpdateAll_succeeds() throws Exception {
        User other = newUser(customerRole, null);
        assertStatus(200, put("/api/v1/users/me/oauth", admin, updateBody(other, null)));
        assertEquals("Updated Name", jdbc.queryForObject("SELECT full_name FROM users WHERE id = ?", String.class, other.getId()));
    }

    @Test
    void US_13_blankPassword_hashAndTokenVersionKept_noEviction() throws Exception {
        String hash = passwordHash(customer.getId());
        long tv = tokenVersion(customer.getId());
        assertStatus(200, put("/api/v1/users/me/oauth", customer, updateBody(customer, "   ")));
        assertEquals(hash, passwordHash(customer.getId()));
        assertEquals(tv, tokenVersion(customer.getId()));
        verify(authCacheService, never()).evictUser(anyLong());
        verify(authCacheService, never()).evictUsers(argThat(ids -> ids != null && ids.contains(customer.getId())));
    }

    @Test
    void US_14_samePassword_tokenVersionKept() throws Exception {
        long tv = tokenVersion(customer.getId());
        assertStatus(200, put("/api/v1/users/me/password", customer, updateBody(customer, "123456")));
        assertEquals(tv, tokenVersion(customer.getId()));
        assertTrue(passwordEncoder.matches("123456", passwordHash(customer.getId())));
    }

    @Test
    void US_15_newPassword_newHash_tokenVersionBumped_evicted_oldTokenRejected() throws Exception {
        String oldToken = bearer(customer);
        assertStatus(200, sendWithToken(HttpMethod.GET, "/api/v1/users/me", oldToken, null));
        String hash = passwordHash(customer.getId());
        long tv = tokenVersion(customer.getId());

        assertStatus(200, sendWithToken(HttpMethod.PUT, "/api/v1/users/me/password", oldToken, updateBody(customer, "brandNew99")));

        assertNotEquals(hash, passwordHash(customer.getId()));
        assertTrue(passwordEncoder.matches("brandNew99", passwordHash(customer.getId())));
        assertEquals(tv + 1, tokenVersion(customer.getId()));
        verify(authCacheService).evictUser(customer.getId());
        assertStatus(401, sendWithToken(HttpMethod.GET, "/api/v1/users/me", oldToken, null));
    }

    @Test
    void US_16_updateResponse_hasNoHotelIdRoleIdRoleName() throws Exception {
        User staff = newUser(customerRole, hotelA);
        Resp r = put("/api/v1/users/me/oauth", staff, updateBody(staff, null));
        assertStatus(200, r);
        for (String key : List.of("hotelId", "roleId", "roleName")) {
            assertTrue(r.data().get(key) == null || r.data().get(key).isNull(),
                    key + " must be absent or null in the update response: " + r.data());
        }
    }

    // ------------------------------------------------------------------ read / delete

    @Test
    void US_17_read_fullResUser() throws Exception {
        User staff = newUser(customerRole, hotelA);
        Resp r = get("/api/v1/users/me", staff);
        assertStatus(200, r);
        assertEquals(staff.getId(), r.data().get("id").asLong());
        assertEquals(staff.getEmail(), r.data().get("email").asText());
        assertEquals(staff.getFullName(), r.data().get("fullName").asText());
        assertEquals(staff.getUserName(), r.data().get("username").asText());
        assertEquals("0900000000", r.data().get("phone").asText());
        assertEquals(customerRole.getId(), r.data().get("roleId").asLong());
        assertEquals(customerRole.getRoleName(), r.data().get("roleName").asText());
        assertEquals(hotelA.getId(), r.data().get("hotelId").asLong());
        for (String key : List.of("createdAt", "updatedAt", "createdBy", "updatedBy")) {
            assertTrue(r.data().has(key), key + " missing: " + r.data());
        }
        assertNull(r.data().get("password"));
    }

    @Test
    void US_18_unknownId_readUpdateDelete_return400_not404() throws Exception {
        long ghost = 987_654_321L;
        assertError(400, "Id isn't exist", get("/api/v1/admin/users/" + ghost, admin));
        Map<String, Object> b = updateBody(customer, null);
        b.put("id", ghost);
        assertError(400, "Id isn't exist", put("/api/v1/users/me/oauth", admin, b));
        assertError(400, "Id isn't exist", delete("/api/v1/admin/users/" + ghost, admin));
    }

    @Test
    void US_19_delete_valid_deletedAndEvicted() throws Exception {
        User victim = newUser(customerRole, null);
        assertStatus(200, delete("/api/v1/admin/users/" + victim.getId(), admin));
        assertEquals(0, count("SELECT COUNT(*) FROM users WHERE id = ?", victim.getId()));
        verify(authCacheService).evictUser(victim.getId());
    }
}
