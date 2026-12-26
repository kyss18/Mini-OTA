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
    void get_all_permission_uses_min_level_and_does_not_duplicate_multi_role_user() {
        Role callerHighRole = newRole(600);
        Role callerLowRole = newRole(605);
        User caller = newUser(callerHighRole);
        caller = userRepository.save(caller);

        Role targetRoleA = newRole(601);
        Role targetRoleB = newRole(602);
        User target = newUser(targetRoleA);
        target = userRepository.save(target);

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
