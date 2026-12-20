package com.Mini_OTA.rebuild.services.User;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateAllLocalDTO;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserUpdateAllLocalTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private com.Mini_OTA.rebuild.cache.AuthCacheService authCacheService;
    @InjectMocks
    private UserService userService;

    // UserService.passwordEncoder is @Autowired field injection, not part of
    // its constructor — @InjectMocks only performs constructor injection here
    // (it stops once one strategy succeeds), so the mock never reaches the
    // field on its own. Wire it in manually.
    @BeforeEach
    void wirePasswordEncoder() {
        ReflectionTestUtils.setField(userService, "passwordEncoder", passwordEncoder);
    }

    private User userWithLevel(Long id, int level) {
        Role role = new Role();
        role.setLevel(level);
        User user = new User();
        user.setId(id);
        // User -> Role is a single ManyToOne (roleEntity); level is read from it.
        user.setRoleEntity(role);
        return user;
    }

    @Test
    void target_not_found_throws_NotFound() {
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            when(userRepository.updateUserALL(2L)).thenReturn(Optional.empty());

            assertThrows(NotFound.class, () -> userService.update_All(2L, new ReqUpdateAllLocalDTO()));

            verify(userRepository, never()).save(any());
        }
    }

    @Test
    void caller_not_found_throws_NotFound() {
        User target = userWithLevel(2L, 5);
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(2L)).thenReturn(Optional.of(target));
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.empty());

            assertThrows(NotFound.class, () -> userService.update_All(2L, new ReqUpdateAllLocalDTO()));

            verify(userRepository, never()).save(any());
        }
    }

    @Test
    void caller_updates_self_throws_Forbidden() {
        User caller = userWithLevel(1L, 3);
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));

            assertThrows(Forbidden.class, () -> userService.update_All(1L, new ReqUpdateAllLocalDTO()));

            verify(userRepository, never()).save(any());
        }
    }

    @Test
    void same_level_target_throws_Forbidden() {
        User caller = userWithLevel(1L, 3);
        User target = userWithLevel(2L, 3);
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(2L)).thenReturn(Optional.of(target));
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));

            assertThrows(Forbidden.class, () -> userService.update_All(2L, new ReqUpdateAllLocalDTO()));

            verify(userRepository, never()).save(any());
        }
    }

    @Test
    void higher_privilege_target_throws_Forbidden() {
        // caller level 3, target level 2 (smaller number = higher rank) -> forbidden
        User caller = userWithLevel(1L, 3);
        User target = userWithLevel(2L, 2);
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(2L)).thenReturn(Optional.of(target));
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));

            assertThrows(Forbidden.class, () -> userService.update_All(2L, new ReqUpdateAllLocalDTO()));

            verify(userRepository, never()).save(any());
        }
    }

    @Test
    void lower_privilege_target_updates_successfully() {
        // caller level 3, target level 4 (larger number = lower rank) -> allowed
        User caller = userWithLevel(1L, 3);
        User target = userWithLevel(2L, 4);
        target.setEmail("old@example.com");
        target.setFullName("Old Name");
        target.setPhone("0000000000");
        target.setUserName("oldUsername");

        ReqUpdateAllLocalDTO req = new ReqUpdateAllLocalDTO();
        req.setEmail("new@example.com");
        req.setPassword("newPassword123");
        req.setPhone("0123456789");
        req.setFullName("New Name");
        req.setUsername("newUsername");

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(2L)).thenReturn(Optional.of(target));
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));
            when(passwordEncoder.encode("newPassword123")).thenReturn("hashed-password");
            when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

            ResUser result = assertDoesNotThrow(() -> userService.update_All(2L, req));

            assertEquals("new@example.com", result.getEmail());
            assertEquals("New Name", result.getFullName());
            assertEquals("0123456789", result.getPhone());
            assertEquals("newUsername", result.getUsername());
            assertEquals("hashed-password", target.getPassword());
            verify(passwordEncoder, times(1)).encode("newPassword123");
            verify(userRepository, times(1)).save(target);
        }
    }

    @Test
    void blank_fields_keep_existing_values_when_another_field_actually_changes() {
        User caller = userWithLevel(1L, 3);
        User target = userWithLevel(2L, 4);
        target.setEmail("kept@example.com");
        target.setFullName("Kept Name");
        target.setPhone("1111111111");
        target.setPassword("kept-hash");
        target.setUserName("keptUsername");

        // Only email actually changes; phone/fullName/username/password are
        // blank/null so the guard below shouldn't trip (at least one real
        // change is present) and those fields should keep their old values.
        ReqUpdateAllLocalDTO req = new ReqUpdateAllLocalDTO();
        req.setEmail("changed@example.com");
        req.setPassword(null);
        req.setPhone("   ");
        req.setFullName(null);
        req.setUsername(null);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(2L)).thenReturn(Optional.of(target));
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));
            when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

            ResUser result = assertDoesNotThrow(() -> userService.update_All(2L, req));

            assertEquals("changed@example.com", result.getEmail());
            assertEquals("Kept Name", result.getFullName());
            assertEquals("1111111111", result.getPhone());
            assertEquals("keptUsername", result.getUsername());
            assertEquals("kept-hash", target.getPassword());
            verify(passwordEncoder, never()).encode(any());
        }
    }

    @Test
    void all_fields_blank_throws_ExceptMessage() {
        User caller = userWithLevel(1L, 3);
        User target = userWithLevel(2L, 4);
        target.setEmail("kept@example.com");
        target.setFullName("Kept Name");
        target.setPhone("1111111111");
        target.setPassword("kept-hash");

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(2L)).thenReturn(Optional.of(target));
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));

            assertThrows(ExceptMessage.class, () -> userService.update_All(2L, new ReqUpdateAllLocalDTO()));

            verify(userRepository, never()).save(any());
        }
    }

    @Test
    void all_fields_identical_to_current_values_throws_ExceptMessage() {
        User caller = userWithLevel(1L, 3);
        User target = userWithLevel(2L, 4);
        target.setEmail("same@example.com");
        target.setFullName("Same Name");
        target.setPhone("2222222222");
        target.setPassword("stored-hash");
        target.setUserName("sameUsername");

        ReqUpdateAllLocalDTO req = new ReqUpdateAllLocalDTO();
        req.setEmail("same@example.com");
        req.setPassword("samePassword");
        req.setPhone("2222222222");
        req.setFullName("Same Name");
        req.setUsername("sameUsername");

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(2L)).thenReturn(Optional.of(target));
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));
            when(passwordEncoder.matches("samePassword", "stored-hash")).thenReturn(true);

            assertThrows(ExceptMessage.class, () -> userService.update_All(2L, req));

            verify(userRepository, never()).save(any());
        }
    }
}
