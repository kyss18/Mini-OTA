package com.Mini_OTA.rebuild.services.User;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.ReqUpdateMeLocal;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

import static org.mockito.Mockito.when;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;


// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@Transactional
public class UserUpdateOwnLocalTest {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserService userService;
    @Test
    void update_own_local(){
        ReqUpdateMeLocal reqUpdateMeLocal = ReqUpdateMeLocal.builder()
                .fullName("")
                .username("test")
                .email("")
                .phone("")
                .password("123456")
                .build();
        try (MockedStatic<JwtUtils> jwtMock =

                     Mockito.mockStatic(JwtUtils.class)) {

            // JwtUtils giả vờ current user id = 1

            jwtMock.when(JwtUtils::getIdUserLogin)
                    .thenReturn(1L);
            User user = userRepository.findById(1L).orElseThrow(()->new NotFound("User not found"));
            String username=user.getUserName();
           User updated= assertDoesNotThrow(() -> userService.update_own(reqUpdateMeLocal));
           assertEquals(username,updated.getUserName());
        }
    }}
