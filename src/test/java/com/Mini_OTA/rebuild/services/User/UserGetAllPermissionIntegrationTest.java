package com.Mini_OTA.rebuild.services.User;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.UserSearchRequest;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.domain.response.Users.ResUserPaginate;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Real DB, real JPQL — the Mockito-based UserGetAllPermissionLocalTest mocks
// the repository call itself, so it can't exercise the actual "having
// min(level) > :level" boundary or the ManyToMany duplicate-row behavior.
// This test does, against real Role/User rows in a rolled-back transaction.
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@Transactional
public class UserGetAllPermissionIntegrationTest {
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
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRoleEntity(role);

        return userRepository.save(user);
    }

    @Test
    void get_all_permission_excludes_same_and_higher_level() {
        Role higherRole = newRole(500);
        Role callerRole = newRole(501);
        Role sameLevelRole = newRole(501);
        Role lowerRole = newRole(502);
        Role muchLowerRole = newRole(503);

        User caller = newUser(callerRole);
        User higherUser = newUser(higherRole);
        User sameLevelUser = newUser(sameLevelRole);
        User lowerUser = newUser(lowerRole);
        User muchLowerUser = newUser(muchLowerRole);

        Pageable pageable = PageRequest.of(0, 50);
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(caller.getId());

            ResUserPaginate result = assertDoesNotThrow(() -> userService.searchUsers(new UserSearchRequest(), pageable));

            List<Long> resultIds = result.getResult().stream().map(ResUser::getId).toList();

            assertTrue(resultIds.contains(lowerUser.getId()), "lower-level user should be visible");
            assertTrue(resultIds.contains(muchLowerUser.getId()), "much-lower-level user should be visible");
            assertFalse(resultIds.contains(higherUser.getId()), "higher-privilege user must not be visible");
            assertFalse(resultIds.contains(sameLevelUser.getId()), "same-level user must not be visible");
            assertFalse(resultIds.contains(caller.getId()), "caller must not see themself");
        }
    }

    @Test
    void get_all_permission_returns_each_lower_level_user_exactly_once() {
        // User↔Role is now ManyToOne (User.roleEntity): one role per user.
        // The join fetch on roleEntity must not duplicate rows.
        Role callerRole = newRole(600);
        User caller = newUser(callerRole);

        Role targetRole = newRole(601);
        User target = newUser(targetRole);

        Pageable pageable = PageRequest.of(0, 50);
        Long callerId = caller.getId();
        Long targetId = target.getId();
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(callerId);

            ResUserPaginate result = assertDoesNotThrow(() -> userService.searchUsers(new UserSearchRequest(), pageable));

            long occurrences = result.getResult().stream()
                    .filter(u -> u.getId().equals(targetId))
                    .count();
            assertEquals(1, occurrences, "user with multiple roles must appear exactly once");
        }
    }
}
