package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.TooManyRequest;
import com.Mini_OTA.rebuild.domain.redis.OAuth2HandoffSession;
import com.Mini_OTA.rebuild.domain.redis.OtpRegisterSession;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqCreateAccountFromProviderDTO;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqLoginOtpDTO;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqRegisterDTO;
import com.Mini_OTA.rebuild.domain.request.Users.ReqCreateUserDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.ResLoginAuth;
import com.Mini_OTA.rebuild.domain.response.Auth.ResOtpSession;
import com.Mini_OTA.rebuild.domain.User;

import com.Mini_OTA.rebuild.domain.request.LoginDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.RestLoginDTO;
import com.Mini_OTA.rebuild.interFace.AuthenticationProvider;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.HashUtils;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import com.Mini_OTA.rebuild.util.constant.StatusAccount;
import jakarta.mail.MessagingException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class AuthService {
    private static final String OTP_REGISTER_PREFIX = "session_mail_OTP:";
    private static final String OTP_LOGIN_PREFIX = "session_login_otp:";
    private static final SecureRandom OTP_RANDOM = new SecureRandom();
    private static final Duration OTP_VALIDITY = Duration.ofMinutes(1);
    // 1 lần dùng, phát sau khi Google OAuth2 redirect về thành công — đổi lấy
    // access_token thật ở POST /auth/oauth2/exchange. Hạn ngắn vì chỉ cần đủ
    // thời gian browser redirect từ backend sang FE rồi FE gọi exchange ngay.
    private static final String OAUTH2_HANDOFF_PREFIX = "oauth2-handoff:";
    private static final Duration OAUTH2_HANDOFF_VALIDITY = Duration.ofMinutes(2);
    // Tài khoản mới qua Google (REGISTER_REQUIRED) dùng chung đúng 1 cơ chế
    // Redis với loginByGoogle (ID-token flow cũ) — "social:" + sessionId — để
    // /auth/session (bước cuối ở /complete-profile) không cần biết tài khoản
    // tới từ flow nào.
    private static final Duration SOCIAL_SESSION_VALIDITY = Duration.ofMinutes(7);

    private final RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private  final UserService userService;
    private final UserRepository userRepository;
    @Autowired
    private AuthenticationManager authenticationManager;
    private final EmailService emailService;
    private final RoleRepository roleRepository;

    public AuthService(RedisTemplate<String, Object> redisTemplate, JwtUtils jwtUtils, UserService userService, UserRepository userRepository, EmailService emailService, RoleRepository roleRepository) {
        this.redisTemplate = redisTemplate;
        this.jwtUtils = jwtUtils;
        this.userService = userService;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.roleRepository = roleRepository;
    }
    public Boolean validateUser(LoginDTO loginDTO){
        Optional<User> optionalUser=this.userService.findByEmail(loginDTO.getEmail());
        if (optionalUser.isPresent()){
            String password=optionalUser.get().getPassword();
            boolean isValid=passwordEncoder.matches(loginDTO.getPassword(),password);
            return isValid;
        }
        else {
            return false;
        }
    }
    public void save_ref(String refToken,String email){
        Optional<User> optionalUser=this.userService.findByEmail(email);
        if(optionalUser.isPresent()){
            User user =optionalUser.get();
            user.setRefreshToken(HashUtils.sha256Hex(refToken));
            this.userRepository.save(user);
        }
    }
    // Used by OAuth2SuccessHandler (server-side /oauth2/authorization/google
    // flow). A servlet redirect handler can't return JSON to the FE's fetch()
    // the way loginByGoogle() (ID-token POST flow) does, so this mints a
    // one-time code instead and the handler puts it in the redirect URL
    // (?code=...) — the FE's /api/account/oauth/callback route exchanges it
    // for a real session via exchangeOAuth2Code() below. No token is ever
    // placed in the URL/redirect itself.
    //
    // Mirrors loginByGoogle()'s 2 outcomes exactly, just reached via redirect
    // instead of a direct response: known email -> LOGIN_SUCCESS handoff;
    // unknown email -> REGISTER_REQUIRED (same "social:" session the ID-token
    // flow uses, so /complete-profile + POST /auth/session need no changes).
    public String loginByGoogleOAuth(String email, String name) {
        Optional<User> optionalUser = this.userRepository.findByEmail(email);
        if (optionalUser.isPresent()) {
            String code = UUID.randomUUID().toString();
            redisTemplate.opsForValue().set(
                    OAUTH2_HANDOFF_PREFIX + code,
                    new OAuth2HandoffSession(optionalUser.get().getId()),
                    OAUTH2_HANDOFF_VALIDITY
            );
            return code;
        }

        String sessionId = UUID.randomUUID().toString();
        ResLoginAuth.ResSession registerSession = new ResLoginAuth.ResSession(
                StatusAccount.REGISTER_REQUIRED, null, sessionId,
                Instant.now().plus(SOCIAL_SESSION_VALIDITY), email, name
        );
        redisTemplate.opsForValue().set("social:" + sessionId, registerSession, SOCIAL_SESSION_VALIDITY);
        return sessionId;
    }

    // Other half of loginByGoogleOAuth(): turns the one-time code from the
    // redirect URL into either a real session (LOGIN_SUCCESS, code consumed
    // immediately — tokens minted fresh here, never stored in Redis) or the
    // REGISTER_REQUIRED session info /complete-profile needs (left in Redis;
    // POST /auth/session consumes it later, same as the ID-token flow).
    public ResponseEntity<ResLoginAuth> exchangeOAuth2Code(String code) throws ExceptMessage {
        String handoffKey = OAUTH2_HANDOFF_PREFIX + code;
        Object handoff = redisTemplate.opsForValue().get(handoffKey);
        if (handoff instanceof OAuth2HandoffSession session) {
            redisTemplate.delete(handoffKey);
            User user = this.userRepository.findById(session.getUserId())
                    .orElseThrow(() -> new ExceptMessage("Code is invalid or expired"));

            String access_Token = this.jwtUtils.createAccessToken(user);
            String refresh_token = this.jwtUtils.createRefToken(user);
            this.save_ref(refresh_token, user.getEmail());

            ResLoginAuth resLoginAuth = new ResLoginAuth();
            resLoginAuth.setSession(new ResLoginAuth.ResSession(
                    StatusAccount.LOGIN_SUCCESS, access_Token, null, null, null, null
            ));
            ResponseCookie springCookie = ResponseCookie
                    .from("refresh-token-Mini", refresh_token)
                    .maxAge(8640000)
                    .path("/api/v1")
                    .build();
            return ResponseEntity
                    .ok()
                    .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                    .body(resLoginAuth);
        }

        Object social = redisTemplate.opsForValue().get("social:" + code);
        if (social instanceof ResLoginAuth.ResSession registerSession
                && registerSession.getStatus() == StatusAccount.REGISTER_REQUIRED) {
            ResLoginAuth resLoginAuth = new ResLoginAuth();
            resLoginAuth.setSession(registerSession);
            return ResponseEntity.ok(resLoginAuth);
        }

        throw new ExceptMessage("Code is invalid or expired");
    }
    public ResponseEntity<ResLoginAuth> loginByGoogle(AuthenticationProvider authenticationProvider) throws Exception{
        Map<String,Object> stringObjectMap= (Map<String, Object>) authenticationProvider.authenticate();

        Optional<User> optionalUser=this.userRepository.findByEmail(stringObjectMap.get("email").toString());
        if (optionalUser.isPresent()){
            User user=optionalUser.get();
            ResLoginAuth resLoginAuth=new ResLoginAuth();
            String access_Token= this.jwtUtils.createAccessToken(user);
            String refresh_token=this.jwtUtils.createRefToken(user);
            ResLoginAuth.ResSession resLoginSession=new ResLoginAuth.ResSession(
                    StatusAccount.LOGIN_SUCCESS,access_Token,null,null,null,
                    null
            );
            this.save_ref(refresh_token,user.getEmail());
           resLoginAuth.setSession(resLoginSession);
            ResponseCookie springCookie = ResponseCookie
                    .from("refresh-token-Mini", refresh_token)
                    .maxAge(8640000)
                    .path("/api/v1")
                    .build();
            return ResponseEntity
                    .ok()
                    .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                    .body(resLoginAuth);
        }
        ResLoginAuth resLoginAuth=new ResLoginAuth();
            String sessionId = UUID.randomUUID().toString();
            ResLoginAuth.ResSession googleDTO=new ResLoginAuth.ResSession(
                    StatusAccount.REGISTER_REQUIRED,null,sessionId,Instant.now().plus(Duration.ofMinutes(7)),
                    stringObjectMap.get("email").toString(),stringObjectMap.get("name").toString()
                    );

            redisTemplate.opsForValue().set(

                    "social:" + sessionId,

                    googleDTO,

                    Duration.ofMinutes(7)

            );
            resLoginAuth.setSession(googleDTO);

            return ResponseEntity.ok(resLoginAuth);


    }
    @Transactional
    public ResponseEntity<RestLoginDTO> createAccountFromProvider(
            ReqCreateAccountFromProviderDTO reqCreateAccountFromProviderDTO,
            ResLoginAuth.ResSession dto){
        User user=new User();
        user.setEmail(dto.getEmail());
        user.setPassword(null);
        user.setRole(RoleEnum.CUSTOMER);
        user.setFullName(dto.getName());
        user.setPhone(reqCreateAccountFromProviderDTO.getPhone());
        user.setUserName(reqCreateAccountFromProviderDTO.getUsername());
        User user_created= this.userService.save_user(user);

        RestLoginDTO.UserLogin userLogin= new RestLoginDTO.UserLogin(
                user_created.getId(),user_created.getEmail(),user_created.getUserName());
        String access_token=this.jwtUtils.createAccessToken(user_created);
        String ref_token=this.jwtUtils.createRefToken(user_created);
        RestLoginDTO restLoginDTO=new RestLoginDTO();
        restLoginDTO.setUser(userLogin);
        restLoginDTO.setAccess_token(access_token);
        ResponseCookie springCookie = ResponseCookie
                .from("refresh-token-Mini", ref_token)
                .maxAge(8640000)
                .httpOnly(true)
                .path("/api/v1")
                .build();
        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                .body(restLoginDTO);
    }

    private ResOtpSession generateAndStoreOtp(String prefix, String email) throws MessagingException {
        String otp = String.format("%06d", OTP_RANDOM.nextInt(1_000_000));
        OtpRegisterSession session = new OtpRegisterSession(passwordEncoder.encode(otp));
        redisTemplate.opsForValue().set(
                prefix + email,
                session,
                OTP_VALIDITY
        );
        this.emailService.sendOtpEmail(email, otp, OTP_VALIDITY.toMinutes());
        return new ResOtpSession(OTP_VALIDITY.getSeconds());
    }

    public ResOtpSession sendOtpRegister(String email) throws MessagingException {
        // Do not check email existence here: revealing it before the caller
        // has proven mailbox control (by submitting the OTP) would let
        // anyone enumerate registered accounts. Send the OTP either way —
        // AuthService.register (via UserService.create_user) is where an
        // already-registered email is actually rejected, after OTP
        // verification.
        String registerKey = OTP_REGISTER_PREFIX + email;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(registerKey))) {
            Long ttl = redisTemplate.getExpire(registerKey, TimeUnit.SECONDS);
            throw new TooManyRequest("Please wait before requesting a new OTP", ttl == null ? 0 : ttl);
        }
        return generateAndStoreOtp(OTP_REGISTER_PREFIX, email);
    }

    public ResOtpSession sendOtpLogin(String email) throws MessagingException, TooManyRequest {
        String key = OTP_LOGIN_PREFIX + email;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            throw new TooManyRequest("Please wait before requesting a new OTP", ttl == null ? 0 : ttl);
        }
        if (this.userRepository.existsByEmail(email)) {
            return generateAndStoreOtp(OTP_LOGIN_PREFIX, email);
        }
        // Email has no account: still occupy the rate-limit key so a repeated
        // request gets the same 429 as a real account would, and no OTP hash
        // is stored/emailed — keeps both existence and non-existence
        // indistinguishable to the caller.
        redisTemplate.opsForValue().set(key, "1", OTP_VALIDITY);
        return new ResOtpSession(OTP_VALIDITY.getSeconds());
    }

    public ResponseEntity<RestLoginDTO> loginByOtp(ReqLoginOtpDTO req) throws ExceptMessage {
        String key = OTP_LOGIN_PREFIX + req.getEmail();
        Object stored = redisTemplate.opsForValue().get(key);
        if (!(stored instanceof OtpRegisterSession session) || !passwordEncoder.matches(req.getOtp(), session.getOtpHash())) {
            throw new ExceptMessage("Otp is not valid");
        }
        redisTemplate.delete(key);

        Optional<User> optionalUser = this.userRepository.findByEmail(req.getEmail());
        if (optionalUser.isEmpty()) {
            throw new NotFound("User not found");
        }
        User user = optionalUser.get();

        String access_token = this.jwtUtils.createAccessToken(user);
        String ref_token = this.jwtUtils.createRefToken(user);
        this.save_ref(ref_token, user.getEmail());

        RestLoginDTO.UserLogin userLogin = new RestLoginDTO.UserLogin(user.getId(), user.getEmail(), user.getUserName());
        userLogin.setHotelId(user.getHotel() != null ? user.getHotel().getId() : null);
        RestLoginDTO restLoginDTO = new RestLoginDTO();
        restLoginDTO.setUser(userLogin);
        restLoginDTO.setAccess_token(access_token);

        ResponseCookie springCookie = ResponseCookie
                .from("refresh-token-Mini", ref_token)
                .maxAge(8640000)
                .path("/api/v1")
                .build();

        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                .body(restLoginDTO);
    }

    public ResponseEntity<RestLoginDTO> register(ReqRegisterDTO req) throws ExceptMessage {
        String key = OTP_REGISTER_PREFIX + req.getEmail();
        OtpRegisterSession session = (OtpRegisterSession) redisTemplate.opsForValue().get(key);
        if (session == null || !passwordEncoder.matches(req.getOtp(), session.getOtpHash())) {
            throw new ExceptMessage("Otp is not valid");
        }

        ReqCreateUserDTO createUserDTO = new ReqCreateUserDTO();
        createUserDTO.setFullName(req.getFullName());
        createUserDTO.setUsername(req.getUsername());
        createUserDTO.setEmail(req.getEmail());
        createUserDTO.setPassword(req.getPassword());
        createUserDTO.setPhone(req.getPhone());
        createUserDTO.setRole(RoleEnum.CUSTOMER);

        this.userService.create_user(createUserDTO);
        redisTemplate.delete(key);

        User user = this.userService.getUser_by_email(req.getEmail());
        String access_token = this.jwtUtils.createAccessToken(user);
        String ref_token = this.jwtUtils.createRefToken(user);
        this.save_ref(ref_token, user.getEmail());

        RestLoginDTO.UserLogin userLogin = new RestLoginDTO.UserLogin(user.getId(), user.getEmail(), user.getUserName());
        userLogin.setHotelId(user.getHotel() != null ? user.getHotel().getId() : null);
        RestLoginDTO restLoginDTO = new RestLoginDTO();
        restLoginDTO.setUser(userLogin);
        restLoginDTO.setAccess_token(access_token);

        ResponseCookie springCookie = ResponseCookie
                .from("refresh-token-Mini", ref_token)
                .maxAge(8640000)
                .path("/api/v1")
                .build();

        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                .body(restLoginDTO);
    }
}
