package com.Mini_OTA.rebuild.services.Auth;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqGuestVerifyOtpDTO;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.GuestOtpService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;

// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class GuestUserCreationIntegrationTest {

    @Autowired
    private GuestOtpService guestOtpService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldCreateUserAfterOtpVerification() throws Exception {
        String email = "admin@gmail.com";

        ReqGuestVerifyOtpDTO request = new ReqGuestVerifyOtpDTO();
        request.setEmail(email);
        request.setOtp("075630");
        request.setFullName("Khoa 3Đ");
        request.setPhone("122222233333");

        // Skip Redis and OTP checking in this test only.

        User createUser = guestOtpService.createUser_Guest(request);



        System.out.println("Email: " + createUser.getEmail());
        System.out.println("Full name: " + createUser.getFullName());
        System.out.println("Phone: " + createUser.getPhone());
    }
}