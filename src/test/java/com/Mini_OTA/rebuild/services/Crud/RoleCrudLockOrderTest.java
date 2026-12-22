package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.RoleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

// CrudServicesTest.md RO-20 [!] — pure Mockito (no Spring context, runs with -PunitOnly):
// RoleService.delete must lock the DEFAULT role row first, then the role being deleted
// (same order as set_default_role / UserService.create), and only then reassign + delete.
class RoleCrudLockOrderTest {

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private static Role role(long id, int level, boolean isDefault) {
        Role r = new Role();
        r.setId(id);
        r.setRoleName("R" + id);
        r.setLevel(level);
        r.setIsDefault(isDefault);
        r.setPermissions(new HashSet<>());
        return r;
    }

    private static void loginAs(long userId) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS512").subject("caller@miniota.com")
                .claim("user", Map.of("id", userId)).issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }

    @Test
    void RO_20_delete_locksDefaultFirst_thenTargetRole() {
        RoleRepository roleRepository = mock(RoleRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuthCacheService cache = mock(AuthCacheService.class);
        RoleService service = new RoleService(roleRepository, mock(PermissionsRepository.class), userRepository, cache);

        Role def = role(40, 40, true);
        Role target = role(30, 30, false);
        User caller = new User();
        caller.setId(7L);
        caller.setRoleEntity(role(2, 2, false));
        loginAs(7L);

        when(roleRepository.findDefaultForUpdate()).thenReturn(Optional.of(def));
        when(roleRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(target));
        when(userRepository.findById(7L)).thenReturn(Optional.of(caller));
        when(userRepository.findIdsByRole(target)).thenReturn(List.of(100L));

        service.delete(30L);

        InOrder order = inOrder(roleRepository, userRepository);
        order.verify(roleRepository).findDefaultForUpdate();
        order.verify(roleRepository).findByIdForUpdate(30L);
        order.verify(userRepository).reassignRole(target, def);
        order.verify(roleRepository).delete(target);
        // The inherited (unlocked) lookup must not be used.
        verify(roleRepository, never()).findRoleById(anyLong());
        verify(roleRepository, never()).findById(any());
    }
}
