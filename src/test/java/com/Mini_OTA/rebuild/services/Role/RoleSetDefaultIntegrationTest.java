package com.Mini_OTA.rebuild.services.Role;

import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// setDefalutRole_test.md — "Set default role" table (rollback row lives in
// RoleDefaultRollbackIntegrationTest). PUT /api/v1/roles/default through the
// real security chain (real JWT, permissions loaded from DB).
@Tag("mysql")
public class RoleSetDefaultIntegrationTest extends RoleDefaultFixture {

    private ResultActions putDefault(String authHeader, String json) throws Exception {
        var req = put("/api/v1/roles/default").contentType(MediaType.APPLICATION_JSON).content(json);
        if (authHeader != null) req.header("Authorization", authHeader);
        return mockMvc.perform(req);
    }

    private ResultActions putDefault(User caller, Long roleId) throws Exception {
        return putDefault(bearer(caller), "{\"roleId\":" + roleId + "}");
    }

    private void assertMemberStillOnlyDefault() {
        assertEquals(List.of(member.getId()), defaultIds(), "Member must stay the only default");
    }

    @Test
    void admin_sets_viewer_as_default() throws Exception {
        Map<Long, Long> usersBefore = userRoleSnapshot();

        putDefault(adminUser, viewer.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(viewer.getId()));

        assertEquals(List.of(viewer.getId()), defaultIds());
        assertFalse(roleFlagSnapshot().get(member.getId()));
        assertEquals(usersBefore, userRoleSnapshot());
    }

    @Test
    void admin_sets_editor_level3_as_default() throws Exception {
        putDefault(adminUser, editor.getId()).andExpect(status().isOk());

        assertEquals(List.of(editor.getId()), defaultIds());
    }

    @Test
    void admin_sets_member_which_is_already_default_is_noop_success() throws Exception {
        Map<Long, Boolean> flagsBefore = roleFlagSnapshot();
        Map<Long, Long> usersBefore = userRoleSnapshot();

        putDefault(adminUser, member.getId()).andExpect(status().isOk());

        assertEquals(flagsBefore, roleFlagSnapshot());
        assertEquals(usersBefore, userRoleSnapshot());
        assertMemberStillOnlyDefault();
    }

    @Test
    void admin_selects_owner_level1_is_rejected() throws Exception {
        putDefault(adminUser, owner.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));

        assertMemberStillOnlyDefault();
    }

    @Test
    void admin_selects_admin_level2_is_rejected() throws Exception {
        putDefault(adminUser, admin.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));

        assertMemberStillOnlyDefault();
    }

    @Test
    void caller_selects_already_default_role_at_or_above_own_privilege_is_rejected() throws Exception {
        // Same level as Member (4) and one level less privileged (5), both with ROLE_UPDATE.
        Role lead = newRoleCommitted("LEAD", 4, "ROLE_UPDATE", "ROLE_READ");
        Role junior = newRoleCommitted("JUNIOR", 5, "ROLE_UPDATE", "ROLE_READ");
        User leadUser = newUserCommitted(lead);
        User juniorUser = newUserCommitted(junior);
        Map<Long, Boolean> flagsBefore = roleFlagSnapshot();

        putDefault(leadUser, member.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));
        putDefault(juniorUser, member.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));

        assertEquals(flagsBefore, roleFlagSnapshot());
        assertMemberStillOnlyDefault();
    }

    @Test
    void caller_without_role_management_permission_is_rejected() throws Exception {
        Role adminNoPerm = newRoleCommitted("ADMIN_NOPERM", 2, "ROLE_READ");
        User caller = newUserCommitted(adminNoPerm);

        putDefault(caller, viewer.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));

        assertMemberStillOnlyDefault();
    }

    @Test
    void unauthenticated_caller_is_rejected() throws Exception {
        putDefault((String) null, "{\"roleId\":" + viewer.getId() + "}")
                .andExpect(status().isUnauthorized());

        assertMemberStillOnlyDefault();
    }

    @Test
    void caller_with_no_assigned_role_is_rejected() throws Exception {
        User noRole = newUserCommitted(null);

        // HTTP: no role -> no permissions -> @PreAuthorize denies.
        putDefault(noRole, viewer.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.statuscode").value(403));
        // Service: the level check itself refuses a caller without a role.
        loginAs(noRole);
        assertThrows(Forbidden.class, () -> roleService.set_default_role(viewer.getId()));

        assertMemberStillOnlyDefault();
    }

    @Test
    void missing_null_boolean_or_badly_formatted_roleId_is_validation_error() throws Exception {
        String auth = bearer(adminUser);
        for (String body : List.of(
                "{}",
                "{\"roleId\":null}",
                "{\"roleId\":true}",
                "{\"roleId\":\"abc\"}",
                "{\"roleId\":{}}",
                "{\"roleId\":[1]}")) {
            putDefault(auth, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.statuscode").value(400));
            assertMemberStillOnlyDefault();
        }
    }

    @Test
    void decimal_roleId_is_validation_error() throws Exception {
        // A fractional value is not a valid ID; it must not be truncated to
        // some other role's ID.
        putDefault(bearer(adminUser), "{\"roleId\":" + viewer.getId() + ".5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statuscode").value(400));

        assertMemberStillOnlyDefault();
    }

    @Test
    void nonexistent_roleId_is_role_not_found() throws Exception {
        putDefault(adminUser, nonExistentRoleId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statuscode").value(404));

        assertMemberStillOnlyDefault();
    }
}
