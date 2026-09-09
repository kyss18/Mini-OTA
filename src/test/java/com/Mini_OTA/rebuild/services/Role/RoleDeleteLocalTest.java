package com.Mini_OTA.rebuild.services.Role;

import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.RoleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class RoleDeleteLocalTest {
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PermissionsRepository permissionsRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private RoleService roleService;

    @Test
    void missing_role_throws_NotFound_and_never_deletes() {
        when(roleRepository.findRoleById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFound.class, () -> roleService.delete_role(99L));

        verify(roleRepository, never()).unlinkRoleFromAllUsers(any());
        verify(roleRepository, never()).delete(any(Role.class));
    }

    @Test
    void deleting_a_role_unlinks_all_users_in_one_call_before_delete() {
        Role role = new Role();
        role.setId(3L);
        when(roleRepository.findRoleById(3L)).thenReturn(Optional.of(role));

        assertDoesNotThrow(() -> roleService.delete_role(3L));

        // single bulk unlink, then the role delete
        InOrder order = inOrder(roleRepository);
        order.verify(roleRepository).unlinkRoleFromAllUsers(3L);
        order.verify(roleRepository).delete(role);
    }
}
