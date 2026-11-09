package com.Mini_OTA.rebuild.services.Role;

import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

// setDefalutRole_test.md — the two "fails mid-transaction" rows. A spy on the
// real repository throws at the chosen step; everything else hits MySQL.
@Tag("mysql")
public class RoleDefaultRollbackIntegrationTest extends RoleDefaultFixture {

    @MockitoSpyBean
    private RoleRepository roleRepositorySpy;
    @MockitoSpyBean
    private UserRepository userRepositorySpy;

    @Test
    void set_viewer_default_fails_after_clearing_member_flag_rolls_back() {
        Long viewerId = viewer.getId();
        Long memberId = member.getId();
        Map<Long, Boolean> flagsBefore = roleFlagSnapshot();
        Map<Long, Long> usersBefore = userRoleSnapshot();
        doThrow(new RuntimeException("injected failure: flag new default"))
                .when(roleRepositorySpy).save(argThat((Role r) ->
                        r != null && viewerId.equals(r.getId()) && Boolean.TRUE.equals(r.getIsDefault())));

        loginAs(adminUser);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> roleService.set_default_role(viewerId));
        assertEquals("injected failure: flag new default", ex.getMessage());

        // Member's flag WAS cleared (and flushed) before the failure...
        verify(roleRepositorySpy).saveAndFlush(argThat((Role r) ->
                r != null && memberId.equals(r.getId()) && Boolean.FALSE.equals(r.getIsDefault())));
        // ...and the rollback restored it.
        assertEquals(List.of(memberId), defaultIds());
        assertEquals(flagsBefore, roleFlagSnapshot());
        assertEquals(usersBefore, userRoleSnapshot());
    }

    @Test
    void delete_fails_after_users_reassigned_rolls_back() {
        Long editorId = editor.getId();
        Map<Long, Long> usersBefore = userRoleSnapshot();
        doThrow(new RuntimeException("injected failure: delete role"))
                .when(roleRepositorySpy).delete(argThat((Role r) -> r != null && editorId.equals(r.getId())));

        loginAs(adminUser);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> roleService.delete_role(editorId));
        assertEquals("injected failure: delete role", ex.getMessage());

        // the bulk reassignment did run before the failing delete
        verify(userRepositorySpy).reassignRole(any(Role.class), any(Role.class));
        assertTrue(roleExists(editorId));
        assertEquals(editorId, roleIdOfUser(editor1.getId()));
        assertEquals(editorId, roleIdOfUser(editor2.getId()));
        assertEquals(usersBefore, userRoleSnapshot());
        assertEquals(List.of(member.getId()), defaultIds());
    }
}
