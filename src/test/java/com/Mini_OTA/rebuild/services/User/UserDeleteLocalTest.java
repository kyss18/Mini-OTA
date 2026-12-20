package com.Mini_OTA.rebuild.services.User;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserDeleteLocalTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @InjectMocks
    private UserService userService;

    @Test
    void missing_user_throws_ExceptMessage_and_never_deletes() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ExceptMessage.class, () -> userService.delete(99L));

        verify(userRepository, never()).deleteById(anyLong());
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void existing_user_with_role_is_deleted_by_id() {
        // User↔Role is ManyToOne (users.role_id) — no user_roles join table
        // to clear any more; deleting the users row is enough.
        Role role = new Role();
        role.setId(1L);
        User user = new User();
        user.setId(5L);
        user.setRoleEntity(role);

        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> userService.delete(5L));

        verify(userRepository).deleteById(5L);
    }
}
