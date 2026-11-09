package com.Mini_OTA.rebuild.services.Role;

import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// setDefalutRole_test.md — "Delete role" table (rollback row lives in
// RoleDefaultRollbackIntegrationTest). DELETE /api/v1/roles/{id} through the
// real security chain.
@Tag("mysql")
public class RoleDeleteDefaultIntegrationTest extends RoleDefaultFixture {

    private ResultActions deleteRole(User caller, Long roleId) throws Exception {
        var req = delete("/api/v1/roles/" + roleId);
        if (caller != null) req.header("Authorization", bearer(caller));
        return mockMvc.perform(req);
    }

    private void assertNothingChanged(Map<Long, Boolean> flagsBefore, Map<Long, Long> usersBefore) {
        assertEquals(flagsBefore, roleFlagSnapshot(), "roles (existence + default flag) must be unchanged");
        assertEquals(usersBefore, userRoleSnapshot(), "user assignments must be unchanged");
    }

    @Test
    void delete_editor_moves_both_editors_to_member_default() throws Exception {
        deleteRole(adminUser, editor.getId()).andExpect(status().isOk());

        assertFalse(roleExists(editor.getId()));
        assertEquals(member.getId(), roleIdOfUser(editor1.getId()));
        assertEquals(member.getId(), roleIdOfUser(editor2.getId()));
        assertEquals(admin.getId(), roleIdOfUser(adminUser.getId()));
        assertEquals(member.getId(), roleIdOfUser(memberUser.getId()));
        assertEquals(viewer.getId(), roleIdOfUser(viewerUser.getId()));
        assertEquals(member.getRoleName(), roleNameLoadedWithUser(editor1.getId()));
        assertEquals(member.getRoleName(), roleNameLoadedWithUser(editor2.getId()));
        assertEquals(List.of(member.getId()), defaultIds());
    }

    @Test
    void delete_eligible_role_with_no_users() throws Exception {
        Role spare = newRoleCommitted("SPARE", 3, "WISHLIST_READ", "VIEW_READ");
        Map<Long, Long> usersBefore = userRoleSnapshot();
        Map<Long, Boolean> flagsBefore = roleFlagSnapshot();

        deleteRole(adminUser, spare.getId()).andExpect(status().isOk());

        assertFalse(roleExists(spare.getId()));
        assertEquals(usersBefore, userRoleSnapshot());
        flagsBefore.remove(spare.getId());
        assertEquals(flagsBefore, roleFlagSnapshot(), "other roles untouched");
        assertEquals(List.of(member.getId()), defaultIds());
    }

    @Test
    void delete_member_while_default_is_rejected() throws Exception {
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(adminUser, member.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statuscode").value(409));

        assertTrue(roleExists(member.getId()));
        assertEquals(List.of(member.getId()), defaultIds());
        assertNothingChanged(flags, users);
    }

    @Test
    void delete_viewer_when_member_default_grants_more_is_rejected() throws Exception {
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(adminUser, viewer.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statuscode").value(409));

        assertTrue(roleExists(viewer.getId()));
        assertEquals(viewer.getId(), roleIdOfUser(viewerUser.getId()));
        assertNothingChanged(flags, users);
    }

    @Test
    void lower_ranked_fallback_that_grants_a_missing_permission_is_rejected() throws Exception {
        // Editor (L3) loses WISHLIST_READ; Member (L4, ranks lower) still grants it.
        tx().executeWithoutResult(s -> {
            Role e = roleRepository.findById(editor.getId()).orElseThrow();
            Set<Permission> perms = new HashSet<>(e.getPermissions());
            perms.removeIf(p -> p.getPermissionName().equals("WISHLIST_READ"));
            e.setPermissions(perms);
            roleRepository.save(e);
        });
        Set<String> editorPerms = tx().execute(s -> roleRepository.findById(editor.getId()).orElseThrow()
                .getPermissions().stream().map(Permission::getPermissionName).collect(Collectors.toSet()));
        assertFalse(editorPerms.contains("WISHLIST_READ"));
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(adminUser, editor.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statuscode").value(409));

        assertTrue(roleExists(editor.getId()));
        assertEquals(editor.getId(), roleIdOfUser(editor1.getId()));
        assertEquals(editor.getId(), roleIdOfUser(editor2.getId()));
        assertNothingChanged(flags, users);
    }

    @Test
    void caller_without_delete_permission_is_rejected() throws Exception {
        Role noDelete = newRoleCommitted("ADMIN_NODELETE", 2, "ROLE_READ", "ROLE_UPDATE");
        User caller = newUserCommitted(noDelete);
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(caller, editor.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));

        assertNothingChanged(flags, users);
    }

    @Test
    void unauthenticated_delete_is_rejected() throws Exception {
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(null, editor.getId())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.statuscode").value(401));
        mockMvc.perform(delete("/api/v1/roles/" + editor.getId()).header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.statuscode").value(401));

        assertNothingChanged(flags, users);
    }

    @Test
    void caller_with_no_assigned_role_is_rejected() throws Exception {
        User noRole = newUserCommitted(null);
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(noRole, editor.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));
        loginAs(noRole);
        assertThrows(com.Mini_OTA.rebuild.domain.Forbidden.class, () -> roleService.delete_role(editor.getId()));

        assertTrue(roleExists(editor.getId()));
        assertNothingChanged(flags, users);
    }

    @Test
    void target_outside_deletion_authority_is_rejected() throws Exception {
        Role peer = newRoleCommitted("ADMIN_PEER", 2, "ROLE_READ");
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(adminUser, owner.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));
        deleteRole(adminUser, admin.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));
        deleteRole(adminUser, peer.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));

        assertNothingChanged(flags, users);
    }

    @Test
    void delete_nonexistent_role_is_not_found() throws Exception {
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(adminUser, nonExistentRoleId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statuscode").value(404))
                .andExpect(jsonPath("$.error").value("Role not found"));

        assertNothingChanged(flags, users);
    }

    @Test
    void no_default_rejects_delete() throws Exception {
        jdbc.update("UPDATE roles SET is_default = 0 WHERE is_default = 1");
        Map<Long, Boolean> flags = roleFlagSnapshot();
        Map<Long, Long> users = userRoleSnapshot();

        deleteRole(adminUser, editor.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statuscode").value(409));

        assertTrue(roleExists(editor.getId()));
        assertEquals(editor.getId(), roleIdOfUser(editor1.getId()));
        assertEquals(editor.getId(), roleIdOfUser(editor2.getId()));
        assertNothingChanged(flags, users);
    }
}
