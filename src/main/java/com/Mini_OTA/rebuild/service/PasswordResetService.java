package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.redis.PasswordResetSession;
import com.Mini_OTA.rebuild.domain.request.Users.ReqForcedPasswordChangeDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqPasswordChangeDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.ResPasswordChangeSession;
import com.Mini_OTA.rebuild.domain.response.Auth.ResPasswordResetVerify;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.HashUtils;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PasswordResetPurpose;
import jakarta.mail.MessagingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;

@Service
public class PasswordResetService {
    private static final String PASSWORD_RESET_PREFIX = "password-reset:";
    // Reverse index userId -> token hash, so a user only ever has one live reset link.
    private static final String PASSWORD_RESET_USER_PREFIX = "password-reset-user:";
    private static final Duration RESET_VALIDITY = Duration.ofMinutes(15);
    // Admin-forced change: session keyed by the hashed session id, plus a reverse index
    // userId -> session hash so a user only ever has one live forced-change session.
    private static final String FORCED_CHANGE_SESSION_PREFIX = "passwordChangeRequireSession:";
    private static final String FORCED_CHANGE_USER_PREFIX = "passwordChangeRequireUser:";
    private static final DateTimeFormatter CHANGED_AT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final String resetPasswordUrl;

    public PasswordResetService(RedisTemplate<String, Object> redisTemplate, UserRepository userRepository,
                                EmailService emailService, PasswordEncoder passwordEncoder,
                                @Value("${app.frontend.reset-password-url}") String resetPasswordUrl) {
        this.redisTemplate = redisTemplate;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.resetPasswordUrl = resetPasswordUrl;
    }

    public void requestPasswordChange() throws MessagingException {
        Long userId = JwtUtils.getIdUserLogin();
        User user = this.userRepository.findById(userId)
                .orElseThrow(() -> new NotFound("User not found"));
        createAndSendResetLink(user, PasswordResetPurpose.CHANGE_PASSWORD);
    }

    // Forgot password: send the reset link only when the email has an account.
    // The caller always gets the same response, so it can't tell which emails exist.
    public void forgotPassword(String email) throws MessagingException {
        Optional<User> optionalUser = this.userRepository.findByEmail(email);
        if (optionalUser.isPresent()) {
            createAndSendResetLink(optionalUser.get(), PasswordResetPurpose.FORGOT_PASSWORD);
        }
    }

    private void createAndSendResetLink(User user, PasswordResetPurpose purpose) throws MessagingException {
        // Invalidate the previous link, if any, before issuing a new one.
        String userKey = PASSWORD_RESET_USER_PREFIX + user.getId();
        Object oldTokenHash = redisTemplate.opsForValue().get(userKey);
        if (oldTokenHash != null) {
            redisTemplate.delete(PASSWORD_RESET_PREFIX + oldTokenHash);
            redisTemplate.delete(userKey);
        }

        // Only the SHA-256 hash is stored; the raw token lives only in the email link.
        String rawToken = UUID.randomUUID().toString();
        String tokenHash = HashUtils.sha256Hex(rawToken);
        PasswordResetSession session = new PasswordResetSession(user.getId(), Instant.now().plus(RESET_VALIDITY), purpose);
        redisTemplate.opsForValue().set(PASSWORD_RESET_PREFIX + tokenHash, session, RESET_VALIDITY);
        redisTemplate.opsForValue().set(userKey, tokenHash, RESET_VALIDITY);
        this.emailService.sendPasswordResetEmail(user.getEmail(), resetPasswordUrl + rawToken, RESET_VALIDITY.toMinutes());
    }

    public ResPasswordResetVerify verifyToken(String rawToken) {
        PasswordResetSession session = findSession(rawToken);
        if (session == null) {
            return new ResPasswordResetVerify(false, null, false);
        }
        Optional<User> optionalUser = this.userRepository.findById(session.getUserId());
        if (optionalUser.isEmpty()) {
            return new ResPasswordResetVerify(false, null, false);
        }
        return new ResPasswordResetVerify(true, session.getExpiresAt(), requiresOldPassword(session, optionalUser.get()));
    }

    public void changePassword(ReqPasswordChangeDTO req) throws ExceptMessage, MessagingException {
        PasswordResetSession session = findSession(req.getToken());
        if (session == null) {
            throw new ExceptMessage("Reset token is invalid or expired");
        }
        User user = this.userRepository.findById(session.getUserId())
                .orElseThrow(() -> new ExceptMessage("Reset token is invalid or expired"));
        // The token is not consumed on a wrong old password, so the user can retry while the link is valid.
        if (requiresOldPassword(session, user)) {
            if (req.getOldPassword() == null || req.getOldPassword().isBlank()) {
                throw new ExceptMessage("Old password is required");
            }
            if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
                throw new ExceptMessage("Old password is incorrect");
            }
        }
        // OAuth-only users have no password yet, so there is nothing to compare against.
        if (user.getPassword() != null && passwordEncoder.matches(req.getNewPassword(), user.getPassword())) {
            throw new ExceptMessage("New password must be different from the current password");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        // Any successful password change satisfies an admin's forced-change requirement.
        user.setRequirePasswordChange(false);
        this.userRepository.save(user);
        redisTemplate.delete(PASSWORD_RESET_PREFIX + HashUtils.sha256Hex(req.getToken()));
        redisTemplate.delete(PASSWORD_RESET_USER_PREFIX + session.getUserId());
        this.emailService.sendPasswordChangedEmail(user.getEmail(), CHANGED_AT_FORMAT.format(Instant.now()));
    }

    // Only a logged-in change request asks for the old password; a forgot-password link can't,
    // and OAuth-only users have no password to check.
    private boolean requiresOldPassword(PasswordResetSession session, User user) {
        return session.getPurpose() == PasswordResetPurpose.CHANGE_PASSWORD && user.getPassword() != null;
    }

    private PasswordResetSession findSession(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return null;
        }
        Object stored = redisTemplate.opsForValue().get(PASSWORD_RESET_PREFIX + HashUtils.sha256Hex(rawToken));
        // An admin-forced session never lives under this prefix; reject it anyway so it can't act as a reset link.
        return stored instanceof PasswordResetSession session
                && session.getPurpose() != PasswordResetPurpose.ADMIN_FORCED_CHANGE ? session : null;
    }

    // Opens the one-time session the user needs to complete an admin-forced password change.
    // Only the raw id goes back to the client; Redis stores its SHA-256 hash.
    public ResPasswordChangeSession createForcedChangeSession() {
        Long userId = JwtUtils.getIdUserLogin();
        User user = this.userRepository.findById(userId)
                .orElseThrow(() -> new NotFound("User not found"));
        if (!user.isRequirePasswordChange()) {
            throw new Forbidden("Password change is not required for this account");
        }

        // Same idea as password-change-request: each call issues a fresh session and kills the previous one.
        String rawSessionId = UUID.randomUUID().toString();
        String sessionHash = HashUtils.sha256Hex(rawSessionId);
        Instant expiresAt = Instant.now().plus(RESET_VALIDITY);
        PasswordResetSession session = new PasswordResetSession(userId, expiresAt, PasswordResetPurpose.ADMIN_FORCED_CHANGE);
        redisTemplate.opsForValue().set(FORCED_CHANGE_SESSION_PREFIX + sessionHash, session, RESET_VALIDITY);

        // passwordChangeRequireUser:{userId} -> hash of the current session. SET ... GET EX swaps it atomically,
        // so even concurrent calls leave only one live session: each one deletes whatever it replaced.
        Object oldSessionHash = redisTemplate.opsForValue()
                .setGet(FORCED_CHANGE_USER_PREFIX + userId, sessionHash, RESET_VALIDITY);
        if (oldSessionHash != null) {
            redisTemplate.delete(FORCED_CHANGE_SESSION_PREFIX + oldSessionHash);
        }
        return new ResPasswordChangeSession(rawSessionId, expiresAt);
    }

    // Admin-forced change: no old password; the user id comes only from the Redis session.
    // Password + requirePasswordChange (+ refresh token) are written by one save, i.e. one UPDATE in one transaction.
    public void changeForcedPassword(ReqForcedPasswordChangeDTO req) throws ExceptMessage, MessagingException {
        String sessionKey = FORCED_CHANGE_SESSION_PREFIX + HashUtils.sha256Hex(req.getSessionId());
        Object stored = redisTemplate.opsForValue().get(sessionKey);
        if (!(stored instanceof PasswordResetSession session)
                || session.getPurpose() != PasswordResetPurpose.ADMIN_FORCED_CHANGE) {
            throw new ExceptMessage("Password change session is invalid or expired");
        }
        User user = this.userRepository.findById(session.getUserId())
                .orElseThrow(() -> new ExceptMessage("Password change session is invalid or expired"));
        if (!user.isRequirePasswordChange()) {
            throw new ExceptMessage("Password change session is invalid or expired");
        }
        if (user.getPassword() != null && passwordEncoder.matches(req.getNewPassword(), user.getPassword())) {
            throw new ExceptMessage("New password must be different from the current password");
        }

        // One-time credential: whoever deletes the key first owns it; a concurrent replay gets false.
        if (!Boolean.TRUE.equals(redisTemplate.delete(sessionKey))) {
            throw new ExceptMessage("Password change session is invalid or expired");
        }
        // Drop the user index, plus any newer session it points to (it would be useless once the flag is cleared).
        Object currentSessionHash = redisTemplate.opsForValue().getAndDelete(FORCED_CHANGE_USER_PREFIX + session.getUserId());
        if (currentSessionHash != null) {
            redisTemplate.delete(FORCED_CHANGE_SESSION_PREFIX + currentSessionHash);
        }

        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        user.setRequirePasswordChange(false);
        // Revoke the stored refresh token so old sessions can't mint new access tokens.
        user.setRefreshToken(null);
        this.userRepository.save(user);
        this.emailService.sendPasswordChangedEmail(user.getEmail(), CHANGED_AT_FORMAT.format(Instant.now()));
    }
}
