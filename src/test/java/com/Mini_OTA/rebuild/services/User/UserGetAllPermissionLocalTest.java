package com.Mini_OTA.rebuild.services.User;

import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.UserSearchRequest;
import com.Mini_OTA.rebuild.domain.response.Users.ResUserPaginate;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.specification.UserSpecification;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserGetAllPermissionLocalTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private com.Mini_OTA.rebuild.cache.AuthCacheService authCacheService;
    @InjectMocks
    private UserService userService;

    @Test
    @SuppressWarnings("unchecked")
    void caller_level_1_queries_repository_with_level_1() {
        Role callerRole = new Role();
        callerRole.setLevel(1);
        User caller = new User();
        caller.setId(1L);
        caller.setRoleEntity(callerRole);

        User visibleUser = new User();
        visibleUser.setId(2L);

        Pageable pageable = PageRequest.of(0, 10);
        UserSearchRequest req = new UserSearchRequest();

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class);
             MockedStatic<UserSpecification> specMock = Mockito.mockStatic(UserSpecification.class, Mockito.CALLS_REAL_METHODS)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));
            when(userRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(visibleUser), pageable, 1));

            ResUserPaginate result = assertDoesNotThrow(() -> userService.searchUsers(req, pageable));

            verify(userRepository).updateUserALL(1L);
            // The caller's level is what the visibility filter is built with.
            specMock.verify(() -> UserSpecification.search(same(req), eq(1)));
            verify(userRepository).findAll(any(Specification.class), any(Pageable.class));
            assertEquals(1, result.getResult().size());
            assertEquals(2L, result.getResult().get(0).getId());
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void caller_level_2_queries_repository_with_level_2() {
        Role callerRole = new Role();
        callerRole.setLevel(2);
        User caller = new User();
        caller.setId(1L);
        caller.setRoleEntity(callerRole);

        Pageable pageable = PageRequest.of(0, 10);
        UserSearchRequest req = new UserSearchRequest();

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class);
             MockedStatic<UserSpecification> specMock = Mockito.mockStatic(UserSpecification.class, Mockito.CALLS_REAL_METHODS)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(userRepository.updateUserALL(1L)).thenReturn(Optional.of(caller));
            when(userRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(), pageable, 0));

            assertDoesNotThrow(() -> userService.searchUsers(req, pageable));

            // Boundary behavior (same-level/higher-privilege users excluded) is
            // enforced by UserSpecification's `role.level > :level` predicate in
            // the real query, not by this mock-based test — only the level
            // wiring is checked here.
            specMock.verify(() -> UserSpecification.search(same(req), eq(2)));
            verify(userRepository).findAll(any(Specification.class), any(Pageable.class));
        }
    }

    @Test
    void caller_not_found_throws_NotFound() {
        Pageable pageable = PageRequest.of(0, 10);
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(99L);
            when(userRepository.updateUserALL(99L)).thenReturn(Optional.empty());

            assertThrows(NotFound.class, () -> userService.searchUsers(new UserSearchRequest(), pageable));
        }
    }
}
