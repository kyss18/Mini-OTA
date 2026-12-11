package com.Mini_OTA.rebuild.services.User;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateAllLocalDTO;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Real DB, real JPQL — mirrors UserGetAllPermissionIntegrationTest: the
// Mockito-based UserUpdateAllLocalTest mocks the repository, so it can't
// exercise the real "min(level)" role loading. This test does, against real
// Role/User rows in a rolled-back transaction.
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@Transactional
public class UserUpdateAllIntegrationTest {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // Levels far outside the app's real seeded hierarchy (1-4, see
    // StartupRunner) so this test's data never overlaps with pre-existing rows.
    private Role newRole(int level) {
        Role role = new Role();
        role.setRoleName("IT_ROLE_" + UUID.randomUUID());
        role.setLevel(level);
        role.setActive(true);
        role.setDescription("integration test role");
        role.setPermissions(Set.of());
        return roleRepository.save(role);
    }

    private User newUser(Role role) {
        User user = new User();
        user.setEmail("it." + UUID.randomUUID() + "@miniota.com");
        user.setFullName("Original Name");
        user.setPhone("0000000000");
        user.setPassword(passwordEncoder.encode("123456"));
        //user.setRoles(Set.of(role));
        return userRepository.save(user);
    }

    @Test
    void caller_updates_lower_privilege_user_successfully() {
        Role callerRole = newRole(700);
        Role targetRole = newRole(701);
        User caller = newUser(callerRole);
        User target = newUser(targetRole);

        ReqUpdateAllLocalDTO req = new ReqUpdateAllLocalDTO();
        req.setEmail("updated." + UUID.randomUUID() + "@miniota.com");
        req.setPassword("newSecurePassword");
        req.setPhone("0987654321");
        req.setFullName("Updated Name");
        req.setUsername("updated_" + UUID.randomUUID());

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(caller.getId());

            ResUser result = assertDoesNotThrow(() -> userService.update_All(target.getId(), req));
            //NotFound forbidden = assertThrows(NotFound.class,()->userService.update_All(4L, req));
            assertEquals(req.getEmail(), result.getEmail());
            assertEquals("Updated Name", result.getFullName());
            assertEquals("0987654321", result.getPhone());
            assertEquals(req.getUsername(), result.getUsername());

            User persisted = userRepository.findById(target.getId()).orElseThrow();
            assertEquals(req.getEmail(), persisted.getEmail());
            assertTrue(passwordEncoder.matches("newSecurePassword", persisted.getPassword()));

            // Repeating the exact same request against the now-updated row
            // is a no-op — must be rejected instead of silently re-saving.
            assertThrows(ExceptMessage.class, () -> userService.update_All(target.getId(), req));
        }
    }

    @Test
    void same_level_target_throws_Forbidden() {
        Role callerRole = newRole(710);
        Role targetRole = newRole(710);
        User caller = newUser(callerRole);
        User target = newUser(targetRole);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(caller.getId());

            assertThrows(Forbidden.class,
                    () -> userService.update_All(target.getId(), new ReqUpdateAllLocalDTO()));
        }
    }

    @Test
    void higher_privilege_target_throws_Forbidden() {
        Role callerRole = newRole(721);
        Role higherRole = newRole(720);
        User caller = newUser(callerRole);
        User higherUser = newUser(higherRole);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(caller.getId());

            assertThrows(Forbidden.class,
                    () -> userService.update_All(higherUser.getId(), new ReqUpdateAllLocalDTO()));
        }
    }

    @Test
    void caller_updates_self_throws_Forbidden() {
        Role callerRole = newRole(730);
        User caller = newUser(callerRole);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(caller.getId());

            assertThrows(Forbidden.class,
                    () -> userService.update_All(caller.getId(), new ReqUpdateAllLocalDTO()));
        }
    }

    @Test
    void nonexistent_target_throws_NotFound() {
        Role callerRole = newRole(740);
        User caller = newUser(callerRole);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(caller.getId());

            assertThrows(NotFound.class,
                    () -> userService.update_All(-1L, new ReqUpdateAllLocalDTO()));
        }
    }
}
