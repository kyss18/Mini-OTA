package com.Mini_OTA.rebuild.services.User;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateMeLocal;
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

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@Transactional
public class UserUpdateOwnLocalTest {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // Own user row (rolled back) instead of relying on a seeded id=1 with a
    // known password.
    private User newUser() {
        User user = new User();
        user.setEmail("it." + UUID.randomUUID() + "@miniota.com");
        user.setFullName("Original Name");
        user.setPhone("0000000000");
        user.setUserName("original_" + UUID.randomUUID());
        user.setPassword(passwordEncoder.encode("123456"));
        return userRepository.save(user);
    }

    @Test
    void update_own_local() {
        User user = newUser();
        String email = user.getEmail();
        String newUsername = "test_" + UUID.randomUUID();

        // Blank fields = "not sent": must keep their current value; only the
        // non-blank username is applied.
        ReqUpdateMeLocal req = ReqUpdateMeLocal.builder()
                .fullName("")
                .username(newUsername)
                .email("")
                .phone("")
                .password("123456")
                .build();

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(user.getId());

            User updated = assertDoesNotThrow(() -> userService.update_own(req));

            assertEquals(newUsername, updated.getUserName());
            assertEquals(email, updated.getEmail());
            assertEquals("Original Name", updated.getFullName());
            assertEquals("0000000000", updated.getPhone());
        }
    }
}
