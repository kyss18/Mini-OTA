package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.ServiceUnavailable;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqGuestVerifyOtpDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.RestLoginDTO;
import com.Mini_OTA.rebuild.util.HashUtils;
import com.Mini_OTA.rebuild.util.JwtUtils;
import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
public class GuestOtpService {
    private static final Logger log = LoggerFactory.getLogger(GuestOtpService.class);
    private static final String OTP_PREFIX = "guest_booking:";
    private static final SecureRandom OTP_RANDOM = new SecureRandom();
    private static final Duration OTP_VALIDITY = Duration.ofMinutes(15);
    // The key includes the OTP's hash, so every issued OTP starts with a fresh count.
    private static final String ATTEMPTS_PREFIX = "guest_booking_attempts:";
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final String INVALID_OTP = "This OTP invalid";
    private final UserService userService;
    private final RoleService roleService;
    private  final JwtUtils jwtUtils;
    // Deletes the key only if it still holds this request's hash, so a failed
    // send can never remove the OTP of a newer concurrent resend.
    private static final RedisScript<Long> DELETE_IF_UNCHANGED = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class
    );
    // Counts a failed guess against the OTP that request actually read. If a
    // resend already replaced it, nothing is counted and the new OTP is untouched.
    // The limit is in the script text because execute() would JSON-serialize it as an argument.
    private static final RedisScript<Long> RECORD_FAILED_ATTEMPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) ~= ARGV[1] then return 0 end "
                    + "local attempts = redis.call('incr', KEYS[2]) "
                    + "if attempts == 1 then redis.call('pexpire', KEYS[2], redis.call('pttl', KEYS[1])) end "
                    + "if attempts >= " + MAX_FAILED_ATTEMPTS + " then redis.call('del', KEYS[1], KEYS[2]) end "
                    + "return attempts",
            Long.class
    );

    private final RedisTemplate<String, Object> redisTemplate;
    private final EmailService emailService;
    private final String hmacSecret;

    public GuestOtpService(UserService userService, RoleService roleService, JwtUtils jwtUtils, RedisTemplate<String, Object> redisTemplate, EmailService emailService,
                           @Value("${app.guest-otp.hmac-secret}") String hmacSecret) {
        this.userService = userService;
        this.roleService = roleService;
        this.jwtUtils = jwtUtils;
        // this.userService = userService;
        if (hmacSecret == null || hmacSecret.isBlank()) {
            throw new IllegalStateException("app.guest-otp.hmac-secret must not be blank");
        }
        this.redisTemplate = redisTemplate;
        this.emailService = emailService;
        this.hmacSecret = hmacSecret;
    }

    public void sendOtp(String email) {
        String otp = String.format("%06d", OTP_RANDOM.nextInt(1_000_000));
        String otpHash = hashOtp(email, otp);
        String key = OTP_PREFIX + email;
        // Single SET with expiry: a resend replaces the old hash and restarts the TTL.
        redisTemplate.opsForValue().set(key, otpHash, OTP_VALIDITY);
        try {
            this.emailService.sendGuestBookingOtpEmail(email, otp, OTP_VALIDITY.toMinutes());
        } catch (MessagingException | RuntimeException e) {
            log.error("Guest OTP: could not send email: {}", e.getMessage());
            deleteIfUnchanged(key, otpHash);
            throw new ServiceUnavailable("Could not send email, please try again later");
        }
    }

    public RestLoginDTO verifyOtp(ReqGuestVerifyOtpDTO reqGuestVerifyOtpDTO) throws ExceptMessage {
        String email=reqGuestVerifyOtpDTO.getEmail();
        String otp=reqGuestVerifyOtpDTO.getOtp();
        String key = OTP_PREFIX + email;
//        if (!(redisTemplate.opsForValue().get(key) instanceof String storedHash)) {
//            throw new ExceptMessage(INVALID_OTP);
//        }
//        boolean matches = MessageDigest.isEqual(
//                hashOtp(email, otp).getBytes(StandardCharsets.UTF_8),
//                storedHash.getBytes(StandardCharsets.UTF_8)
//        );
//        if (!matches) {
//            String attemptsKey = ATTEMPTS_PREFIX + email + ":" + storedHash;
//            redisTemplate.execute(RECORD_FAILED_ATTEMPT, List.of(key, attemptsKey), storedHash);
//            throw new ExceptMessage(INVALID_OTP);
//        }
//        // Only the request whose delete succeeds wins: a concurrent verify or a
//        // resend after the read above leaves this returning 0.
//        Long consumed = redisTemplate.execute(DELETE_IF_UNCHANGED, List.of(key), storedHash);
//        if (!Long.valueOf(1L).equals(consumed)) {
//            throw new ExceptMessage(INVALID_OTP);
//        }
        RestLoginDTO restLoginDTO=new RestLoginDTO();
        String refreshToken;
        User user=isGuest(email);
        if (user!=null){
            refreshToken= this.jwtUtils.createRefToken(user);

        }
        else {
            User guestUser = createUser_Guest(reqGuestVerifyOtpDTO);
            refreshToken = this.jwtUtils.createRefToken(guestUser);
        }
        restLoginDTO.setAccess_token(refreshToken);
        restLoginDTO.setUser(new RestLoginDTO.UserLogin(user.getId(),user.getEmail(),user.getUserName()));
    return restLoginDTO;
    }
    public User isGuest(String email) {
        Optional<User> user=this.userService.findByEmail(email);
        if (user.isPresent()){
            return user.get();
        }
        return null;
    }
    public User createUser_Guest(ReqGuestVerifyOtpDTO reqGuestVerifyOtpDTO) throws ExceptMessage{
        Role role=this.roleService.fetch_role(1L);
        User user = new User();
        user.setEmail(reqGuestVerifyOtpDTO.getEmail());
        user.setFullName(reqGuestVerifyOtpDTO.getFullName());
        user.setPhone(reqGuestVerifyOtpDTO.getPhone());
        user.setIsRegister(true);
        user.setRoleEntity(role);
        return this.userService.save_user(user);
    }
    private String hashOtp(String email, String otp) {
        return HashUtils.hmacSha256Hex(hmacSecret, email + ":" + otp);
    }

    private void deleteIfUnchanged(String key, String otpHash) {
        try {
            redisTemplate.execute(DELETE_IF_UNCHANGED, List.of(key), otpHash);
        } catch (RuntimeException e) {
            // The entry still expires through its TTL; keep the original send failure.
            log.warn("Guest OTP: cleanup failed: {}", e.getMessage());
        }
    }

    public void verifyOtp(String s, String s1) {
    }
}
