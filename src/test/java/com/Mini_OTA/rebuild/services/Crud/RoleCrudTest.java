package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.service.crud.RoleCrud;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.*;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;

// CrudServicesTest.md §2 — RoleService, /api/v1/roles. Smaller level = more privilege.
// Caller = fixture `admin` (level 2, every permission). Lock order (RO-20) is checked in
// RoleCrudLockOrderTest (pure Mockito).
//
// The default role is global: the real default is un-flagged for the test and restored after.
@Tag("mysql")
class RoleCrudTest extends CrudFixture {
    private static final String URL = "/api/v1/roles";

    @Autowired private RoleCrud roleService;

    private List<Long> originalDefaults;
    private Role defaultRole;

    @BeforeEach
    void flagFixtureDefault() {
        originalDefaults = jdbc.queryForList("SELECT roleid FROM roles WHERE is_default = 1", Long.class);
        if (originalDefaults.isEmpty()) {
            originalDefaults = jdbc.queryForList("SELECT roleid FROM roles WHERE role_name = 'CUSTOMER'", Long.class);
        }
        jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");
        defaultRole = newRole("DEFAULT", 40, "WISHLIST_READ");
        jdbc.update("UPDATE roles SET is_default = 1 WHERE roleid = ?", defaultRole.getId());
    }

    @AfterEach
    void restoreDefault() {
        jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");
        for (Long id : originalDefaults) {
            jdbc.update("UPDATE roles SET is_default = 1 WHERE roleid = ?", id);
        }
    }

    private Long permId(String name) {
        return permissionsRepository.findAll().stream()
                .filter(p -> p.getPermissionName().equals(name)).map(Permission::getId).findFirst().orElseThrow();
    }

    private Map<String, Object> createBody(String label, int level, Collection<Long> permissionIds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("roleName", uname(label));
        m.put("description", "created by test");
        m.put("level", level);
        m.put("permissionIds", permissionIds);
        return m;
    }

    private long rolesNamed(String name) {
        return count("SELECT COUNT(*) FROM roles WHERE role_name = ?", name);
    }

    private boolean roleExists(Long id) {
        return count("SELECT COUNT(*) FROM roles WHERE roleid = ?", id) == 1;
    }

    private Map<String, Object> roleRow(Long id) {
        return row("SELECT level, active, description, is_default FROM roles WHERE roleid = ?", id);
    }

    private static boolean bool(Object v) {
        if (v instanceof Boolean b) return b;
        if (v instanceof Number n) return n.intValue() != 0;
        if (v instanceof byte[] bytes) return bytes.length > 0 && bytes[0] != 0;
        return Boolean.parseBoolean(String.valueOf(v));
    }

    // ------------------------------------------------------------------ create

    @Test
    void RO_01_createLevel3_succeeds() throws Exception {
        Resp r = post(URL, admin, createBody("L3", 3, List.of(permId("WISHLIST_READ"))));
        assertStatus(200, r);
        assertEquals(3, r.data().get("level").asInt());
        assertEquals(1, rolesNamed(uname("L3")));
    }

    @Test
    void RO_02_createLevel2_returns403() throws Exception {
        assertStatus(403, post(URL, admin, createBody("L2", 2, List.of(permId("WISHLIST_READ")))));
        assertEquals(0, rolesNamed(uname("L2")));
    }

    @Test
    void RO_03_createLevel1_returns403() throws Exception {
        assertStatus(403, post(URL, admin, createBody("L1", 1, List.of(permId("WISHLIST_READ")))));
        assertEquals(0, rolesNamed(uname("L1")));
    }

    @Test
    void RO_04_duplicateName_returns400_not409() throws Exception {
        Role existing = newRole("DUP", 30, "WISHLIST_READ");
        Map<String, Object> b = createBody("x", 30, List.of(permId("WISHLIST_READ")));
        b.put("roleName", existing.getRoleName());
        assertError(400, "Role name already exists", post(URL, admin, b));
        assertEquals(1, rolesNamed(existing.getRoleName()));
    }

    @Test
    void RO_05_emptyPermissionIds_returns400() throws Exception {
        assertError(400, "Permission is required", post(URL, admin, createBody("NoPerm", 30, List.of())));
        assertEquals(0, rolesNamed(uname("NoPerm")));
    }

    @Test
    void RO_06_unknownPermission_returns404() throws Exception {
        Resp r = post(URL, admin, createBody("BadPerm", 30, List.of(permId("WISHLIST_READ"), 987_654_321L)));
        assertError(404, "Permission not found", r);
        assertEquals(0, rolesNamed(uname("BadPerm")));
    }

    // ------------------------------------------------------------------ update

    @Test
    void RO_07_updateLevel3_onlyDescription_levelAndActiveKept() throws Exception {
        Role role = newRole("U7", 3, "WISHLIST_READ");
        Resp r = patch(URL + "/" + role.getId(), admin, Map.of("description", "new description"));
        assertStatus(200, r);
        Map<String, Object> row = roleRow(role.getId());
        assertEquals(3, ((Number) row.get("level")).intValue());
        assertTrue(bool(row.get("active")));
        assertEquals("new description", row.get("description"));
    }

    @Test
    void RO_08_updateLevel2or1Role_returns403() throws Exception {
        Role l2 = newRole("U8a", 2, "WISHLIST_READ");
        Role l1 = newRole("U8b", 1, "WISHLIST_READ");
        assertStatus(403, patch(URL + "/" + l2.getId(), admin, Map.of("description", "hack")));
        assertStatus(403, patch(URL + "/" + l1.getId(), admin, Map.of("description", "hack")));
        assertEquals("CrudServicesTest fixture", roleRow(l2.getId()).get("description"));
        assertEquals("CrudServicesTest fixture", roleRow(l1.getId()).get("description"));
    }

    @Test
    void RO_09_updateLevel3To2or1_returns403() throws Exception {
        Role role = newRole("U9", 3, "WISHLIST_READ");
        assertStatus(403, patch(URL + "/" + role.getId(), admin, Map.of("level", 2)));
        assertStatus(403, patch(URL + "/" + role.getId(), admin, Map.of("level", 1)));
        assertEquals(3, ((Number) roleRow(role.getId()).get("level")).intValue());
    }

    @Test
    void RO_10_updateLevel3To4_succeeds() throws Exception {
        Role role = newRole("U10", 3, "WISHLIST_READ");
        Resp r = patch(URL + "/" + role.getId(), admin, Map.of("level", 4));
        assertStatus(200, r);
        assertEquals(4, ((Number) roleRow(role.getId()).get("level")).intValue());
    }

    // ------------------------------------------------------------------ read

    @Test
    void RO_11_read_includesPermissions() throws Exception {
        Role role = newRole("R11", 30, "WISHLIST_READ", "VIEW_READ");
        Resp r = get(URL + "/" + role.getId(), admin);
        assertStatus(200, r);
        Set<String> names = new HashSet<>();
        r.data().get("permissions").forEach(p -> names.add(p.get("permissionName").asText()));
        assertEquals(Set.of("WISHLIST_READ", "VIEW_READ"), names);
    }

    @Test
    void RO_12_unknownId_readUpdate_return404() throws Exception {
        assertError(404, "Role not found", get(URL + "/987654321", admin));
        assertError(404, "Role not found", patch(URL + "/987654321", admin, Map.of("description", "x")));
    }

    // ------------------------------------------------------------------ delete

    @Test
    void RO_13_deleteEqualOrHigherLevel_returns403() throws Exception {
        Role l2 = newRole("D13a", 2, "WISHLIST_READ");
        Role l1 = newRole("D13b", 1, "WISHLIST_READ");
        assertStatus(403, delete(URL + "/" + l2.getId(), admin));
        assertStatus(403, delete(URL + "/" + l1.getId(), admin));
        assertTrue(roleExists(l2.getId()));
        assertTrue(roleExists(l1.getId()));
    }

    @Test
    void RO_14_deleteDefaultRole_returns409() throws Exception {
        assertError(409, "Cannot delete the default role", delete(URL + "/" + defaultRole.getId(), admin));
        assertTrue(roleExists(defaultRole.getId()));
        assertEquals(List.of(defaultRole.getId()), jdbc.queryForList("SELECT roleid FROM roles WHERE is_default = 1", Long.class));
    }

    @Test
    void RO_15_deleteWithoutDefaultConfigured_returns409() throws Exception {
        Role role = newRole("D15", 45, "WISHLIST_READ");
        jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");
        assertError(409, "No default role is configured", delete(URL + "/" + role.getId(), admin));
        assertTrue(roleExists(role.getId()));
    }

    @Test
    void RO_16_defaultHasHigherPrivilegeThanDeleted_returns409() throws Exception {
        Role role = newRole("D16", 45, "WISHLIST_READ"); // default is level 40 (< 45 = more privilege)
        User u = newUser(role, null);
        assertError(409, "higher privilege", delete(URL + "/" + role.getId(), admin));
        assertTrue(roleExists(role.getId()));
        assertEquals(role.getId(), count("SELECT role_id FROM users WHERE id = ?", u.getId()));
    }

    @Test
    void RO_17_defaultHasPermissionDeletedLacks_returns409() throws Exception {
        Role role = newRole("D17", 30, "VIEW_READ"); // default has WISHLIST_READ
        assertError(409, "grants permissions", delete(URL + "/" + role.getId(), admin));
        assertTrue(roleExists(role.getId()));
    }

    @Test
    void RO_18_deleteRoleWithUsers_movedToDefault_tokenVersionBumped_cacheEvicted() throws Exception {
        Role role = newRole("D18", 30, "WISHLIST_READ", "VIEW_READ");
        User u1 = newUser(role, null);
        User u2 = newUser(role, null);
        long tv1 = count("SELECT token_version FROM users WHERE id = ?", u1.getId());
        long tv2 = count("SELECT token_version FROM users WHERE id = ?", u2.getId());

        assertStatus(200, delete(URL + "/" + role.getId(), admin));

        assertFalse(roleExists(role.getId()));
        assertEquals(defaultRole.getId(), count("SELECT role_id FROM users WHERE id = ?", u1.getId()));
        assertEquals(defaultRole.getId(), count("SELECT role_id FROM users WHERE id = ?", u2.getId()));
        assertEquals(tv1 + 1, count("SELECT token_version FROM users WHERE id = ?", u1.getId()));
        assertEquals(tv2 + 1, count("SELECT token_version FROM users WHERE id = ?", u2.getId()));
        verify(authCacheService).evictUsers(argThat(ids -> ids != null
                && new HashSet<>(ids).equals(Set.of(u1.getId(), u2.getId()))));
        verify(authCacheService).evictRole(role.getId());
    }

    @Test
    void RO_19_deleteRoleWithoutUsers_succeeds() throws Exception {
        Role role = newRole("D19", 30, "WISHLIST_READ");
        assertStatus(200, delete(URL + "/" + role.getId(), admin));
        assertFalse(roleExists(role.getId()));
        assertEquals(List.of(defaultRole.getId()), jdbc.queryForList("SELECT roleid FROM roles WHERE is_default = 1", Long.class));
    }

    // RO-20 (lock order) -> RoleCrudLockOrderTest.

    @Test
    void RO_21_deleteAndSetDefaultConcurrently_noDeadlock_consistent() throws Exception {
        Role toDelete = newRole("D21x", 30, "WISHLIST_READ", "VIEW_READ");
        Role newDefault = newRole("D21y", 35, "WISHLIST_READ");
        User member = newUser(toDelete, null);

        List<Callable<?>> tasks = new ArrayList<>();
        tasks.add(() -> {
            loginAs(admin);
            roleService.delete(toDelete.getId());
            return "OK";
        });
        tasks.add(() -> {
            loginAs(admin);
            roleService.set_default_role(newDefault.getId());
            return "OK";
        });
        List<Object> results = race(tasks);

        for (Object res : results) {
            String s = String.valueOf(res);
            assertFalse(s.contains("Deadlock") || s.contains("CannotAcquireLock") || s.contains("PessimisticLock")
                    || s.contains("LockTimeout") || s.contains("Timeout"), "lock failure: " + results);
        }
        List<Long> defaults = jdbc.queryForList("SELECT roleid FROM roles WHERE is_default = 1", Long.class);
        assertEquals(1, defaults.size(), "exactly one default: " + defaults + " results=" + results);
        Long memberRole = jdbc.queryForObject("SELECT role_id FROM users WHERE id = ?", Long.class, member.getId());
        assertNotNull(memberRole);
        assertTrue(roleExists(memberRole), "member must point at an existing role");
        if (!roleExists(toDelete.getId())) {
            assertTrue(Set.of(defaultRole.getId(), newDefault.getId()).contains(memberRole),
                    "moved to a default role: " + memberRole);
        }
    }

    @Test
    void RO_22_list_filteredByCallerLevel() throws Exception {
        Role l1 = newRole("L1", 1, "WISHLIST_READ");
        Role l2 = newRole("L2", 2, "WISHLIST_READ");
        Role l3 = newRole("L3", 3, "WISHLIST_READ");
        Resp r = get(URL, admin);
        assertStatus(200, r);
        Set<Long> got = new HashSet<>(ids(r.data()));
        r.data().forEach(n -> assertTrue(n.get("level").asInt() > 2, "level must be below caller (>2): " + n));
        assertTrue(got.contains(l3.getId()));
        assertFalse(got.contains(l2.getId()));
        assertFalse(got.contains(l1.getId()));
    }
}
