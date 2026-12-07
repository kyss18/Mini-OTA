package com.Mini_OTA.rebuild.services.Role;

import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.RoleService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Unit view of RoleService.delete_role under the default-role spec
// (docs/modules/Role/setDefalutRole.md): lock default, lock target, check
// caller, reject default / no default / privilege-escalating fallback, then
// bulk-reassign users to the default BEFORE deleting the role. The DB-backed
// behaviour is covered by RoleDeleteDefaultIntegrationTest.
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class RoleDeleteLocalTest {
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PermissionsRepository permissionsRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private com.Mini_OTA.rebuild.cache.AuthCacheService authCacheService;
    @InjectMocks
    private RoleService roleService;

    private MockedStatic<JwtUtils> jwt;
    private Role adminRole, editorRole, memberRole, viewerRole;

    private static Permission perm(long id) {
        Permission p = new Permission();
        p.setId(id);
        p.setPermissionName("P" + id);
        return p;
    }

    private static Role role(long id, int level, boolean isDefault, long... permIds) {
        Role r = new Role();
        r.setId(id);
        r.setLevel(level);
        r.setIsDefault(isDefault);
        r.setRoleName("R" + id);
        r.setPermissions(new HashSet<>(Arrays.stream(permIds).mapToObj(RoleDeleteLocalTest::perm).toList()));
        return r;
    }

    @BeforeEach
    void setUp() {
        adminRole = role(2, 2, false, 100, 101);
        editorRole = role(3, 3, false, 1, 2, 3);
        memberRole = role(4, 4, true, 1);
        viewerRole = role(5, 5, false, 3);

        User caller = new User();
        caller.setId(42L);
        caller.setRoleEntity(adminRole);
        jwt = Mockito.mockStatic(JwtUtils.class);
        jwt.when(JwtUtils::getIdUserLogin).thenReturn(42L);
        when(userRepository.findById(42L)).thenReturn(Optional.of(caller));
        when(roleRepository.findDefaultForUpdate()).thenReturn(Optional.of(memberRole));
        when(roleRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(editorRole));
        when(roleRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(memberRole));
        when(roleRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(viewerRole));
    }

    @AfterEach
    void tearDown() {
        jwt.close();
    }

    private void verifyNothingWritten() {
        verify(userRepository, never()).reassignRole(any(), any());
        verify(roleRepository, never()).delete(any(Role.class));
    }

    @Test
    void missing_role_throws_NotFound_and_never_reassigns_or_deletes() {
        when(roleRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThrows(NotFound.class, () -> roleService.delete_role(99L));
        verifyNothingWritten();
    }

    @Test
    void eligible_role_locks_default_then_target_and_reassigns_users_before_delete() {
        assertDoesNotThrow(() -> roleService.delete_role(3L));

        InOrder order = inOrder(roleRepository, userRepository);
        order.verify(roleRepository).findDefaultForUpdate();
        order.verify(roleRepository).findByIdForUpdate(3L);
        order.verify(userRepository).reassignRole(editorRole, memberRole);
        order.verify(roleRepository).delete(editorRole);
    }

    @Test
    void deleting_the_default_role_is_Confict() {
        assertThrows(Confict.class, () -> roleService.delete_role(4L));
        verifyNothingWritten();
    }

    @Test
    void no_default_role_is_Confict() {
        when(roleRepository.findDefaultForUpdate()).thenReturn(Optional.empty());

        assertThrows(Confict.class, () -> roleService.delete_role(3L));
        verifyNothingWritten();
    }

    @Test
    void more_privileged_default_than_target_is_Confict() {
        // Viewer (L5) has P3 only; Member default (L4) ranks higher and grants P1.
        assertThrows(Confict.class, () -> roleService.delete_role(5L));
        verifyNothingWritten();
    }

    @Test
    void default_granting_a_permission_the_target_lacks_is_Confict() {
        editorRole.setPermissions(new HashSet<>(java.util.List.of(perm(2), perm(3))));

        assertThrows(Confict.class, () -> roleService.delete_role(3L));
        verifyNothingWritten();
    }

    @Test
    void target_at_or_above_caller_level_is_Forbidden() {
        Role peer = role(7, 2, false, 1);
        Role ownerRole = role(1, 1, false, 1);
        when(roleRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(peer));
        when(roleRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(ownerRole));

        assertThrows(Forbidden.class, () -> roleService.delete_role(7L));
        assertThrows(Forbidden.class, () -> roleService.delete_role(1L));
        verifyNothingWritten();
    }
}
