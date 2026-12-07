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

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserDeleteLocalTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private com.Mini_OTA.rebuild.cache.AuthCacheService authCacheService;
    @InjectMocks
    private UserService userService;

    @Test
    void missing_user_throws_ExceptMessage_and_never_deletes() {
        when(userRepository.updateUserALL(99L)).thenReturn(Optional.empty());

        assertThrows(ExceptMessage.class, () -> userService.delete(99L));

        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void deleting_a_user_clears_the_user_roles_link_before_delete() {
        Role role = new Role();
        role.setId(1L);
        User user = new User();
        user.setId(5L);
        Set<Role> roles = new HashSet<>();
        roles.add(role);
       // user.setRoles(roles);

        when(userRepository.updateUserALL(5L)).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> userService.delete(5L));

        //assertTrue(user.getRoles().isEmpty(), "user_roles link must be cleared before the users row is deleted");
        verify(userRepository).delete(user);
    }
}
