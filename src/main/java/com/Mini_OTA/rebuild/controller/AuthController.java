package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.request.Auth.GoogleToken;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqCreateAccountFromProviderDTO;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqGuestSendOtpDTO;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqGuestVerifyOtpDTO;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqLoginOtpDTO;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqOAuth2ExchangeDTO;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqOtpEmailDTO;
import com.Mini_OTA.rebuild.domain.request.Auth.ReqRegisterDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.ResCurrentUser;
import com.Mini_OTA.rebuild.domain.response.Auth.ResLoginAuth;
import com.Mini_OTA.rebuild.domain.response.Auth.ResOtpSession;
import com.Mini_OTA.rebuild.domain.response.Auth.ResPasswordResetVerify;
import com.Mini_OTA.rebuild.domain.Unauthorized;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.LoginDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.RestLoginDTO;
import com.Mini_OTA.rebuild.interFace.AuthenticationProvider;
import com.Mini_OTA.rebuild.interFace.implement.GoogleLoginProvider;
import com.Mini_OTA.rebuild.service.AuthService;
import com.Mini_OTA.rebuild.service.GuestOtpService;
import com.Mini_OTA.rebuild.service.PasswordResetService;
import com.Mini_OTA.rebuild.service.UserService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final UserService userservice;
    private final JwtUtils jwtUtils;
    private final AuthenticationManager authenticationManager;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PasswordResetService passwordResetService;
    private final GuestOtpService guestOtpService;

    public AuthController(AuthService authService, UserService userservice, JwtUtils jwtUtils, AuthenticationManager authenticationManager, RedisTemplate<String, Object> redisTemplate, PasswordResetService passwordResetService, GuestOtpService guestOtpService) {
        this.authService = authService;
        this.userservice = userservice;
        this.jwtUtils = jwtUtils;
        this.authenticationManager = authenticationManager;
        this.redisTemplate = redisTemplate;
        this.passwordResetService = passwordResetService;
        this.guestOtpService = guestOtpService;
    }
    @PostMapping("/login")
    @ResponseBody
    public ResponseEntity<RestLoginDTO> login(@Valid @RequestBody LoginDTO loginDTO){
        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                loginDTO.getEmail(), loginDTO.getPassword());
        Authentication authentication;
        try {

            authentication =

                    authenticationManager.authenticate(authenticationToken);

            // login success

        } catch (BadCredentialsException e) {

            throw new BadCredentialsException("Email or password is incorrect");

        }
        //Authentication authentication = authenticationManager.authenticate(authenticationToken);

        com.Mini_OTA.rebuild.domain.response.Auth.ResPrincipal resPrincipal = this.jwtUtils.getPrincipal(authentication);
        RestLoginDTO.UserLogin userLogin= new RestLoginDTO.UserLogin(resPrincipal.getId(),resPrincipal.getEmail(),resPrincipal.getName());
        userLogin.setHotelId(resPrincipal.getHotelId());
        RestLoginDTO restLoginDTO = new RestLoginDTO();
        String access_token=this.jwtUtils.createAccessToken(authentication);
        restLoginDTO.setUser(userLogin);
        restLoginDTO.setAccess_token(access_token);
        String ref_token=this.jwtUtils.createRefToken(authentication);
        this.authService.save_ref(ref_token,resPrincipal.getEmail());
        ResponseCookie springCookie = ResponseCookie
                .from("refresh-token-Mini", ref_token)
                .maxAge(8640000)
                .path("/api/v1")
                .build();
        return  ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                .body(restLoginDTO);
    }

    @RequestMapping(value = "/refresh", method = {RequestMethod.GET, RequestMethod.POST})
    @ResponseBody
    @ApiMessage("Renew Reftoken")
    public ResponseEntity<RestLoginDTO> ref_Token(@CookieValue(name = "refresh-token-Mini") String
                                                        refreshToken) throws Exception{
        // Every check reads the DB (never the auth cache): 1) signature + expiry, 2) the token's hash is the
        // one stored in users.refresh_token, 3) its tokenVersion claim equals users.token_version.
        // Any failure -> 401 TOKEN_REVOKED. Refresh never bumps the version.
        Jwt jwt;
        try {
            jwt=this.jwtUtils.checkRefValid(refreshToken);
        } catch (JwtException e) {
            throw new Unauthorized(Unauthorized.TOKEN_REVOKED, "Refresh token is invalid or expired");
        }
        String email=jwt.getSubject();
        User user = email == null ? null : this.userservice.findByRefreshTokenAndEmail(refreshToken,email);
        if (user == null ){
            throw new Unauthorized(Unauthorized.TOKEN_REVOKED, "Refresh token has been revoked");
        }
        Integer tokenVersion = JwtUtils.getTokenVersion(jwt);
        if (!Objects.equals(tokenVersion, user.getTokenVersion())) {
            throw new Unauthorized(Unauthorized.TOKEN_REVOKED, "Refresh token has been revoked");
        }
        // New tokens are built from the DB row just loaded (tokenVersion included), never from the old token.
        RestLoginDTO restLoginDTO=new RestLoginDTO();
        RestLoginDTO.UserLogin user_rest=new RestLoginDTO.UserLogin(user.getId(),user.getEmail(),user.getUserName());
        user_rest.setHotelId(user.getHotel() != null ? user.getHotel().getId() : null);
        String access_token=this.jwtUtils.createAccessToken(user);
        restLoginDTO.setAccess_token(access_token);
        restLoginDTO.setUser(user_rest);

        String ref_Token=this.jwtUtils.createRefToken(user);
        this.authService.save_ref(ref_Token, email);
        ResponseCookie springCookie = ResponseCookie
                .from("refresh-token-Mini", ref_Token)
                .maxAge(8640000)
                .httpOnly(true)
                .path("/api/v1")
                .build();
        return  ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                .body(restLoginDTO);
    }
    // Danh tính + quyền THẬT (Role/Permission) của chính người đang đăng
    // nhập — không cần @PreAuthorize riêng, ai đăng nhập cũng xem được QUYỀN
    // CỦA CHÍNH MÌNH (không phải người khác). Frontend dùng endpoint này để
    // ẩn/hiện nav + nút hành động theo đúng quyền thật thay vì fail-open như
    // trước (đã tự kiểm chứng /auth/me chưa tồn tại lúc làm phần đó).
    @GetMapping("/me")
    @ResponseBody
    @ApiMessage("Get my identity and permissions")
    public ResponseEntity<ResCurrentUser> me() throws ExceptMessage {
        String email = JwtUtils.getCurrentUserLogin()
                .orElseThrow(() -> new ExceptMessage("Not authenticated"));
        User user = this.userservice.findByEmailWithPermissions(email)
                .orElseThrow(() -> new ExceptMessage("User not found"));
        ResCurrentUser res = new ResCurrentUser();
        res.setId(user.getId());
        res.setEmail(user.getEmail());
        res.setName(user.getFullName());
        res.setHotelId(user.getHotel() != null ? user.getHotel().getId() : null);
        res.setRole(user.getRoleEntity());
        return ResponseEntity.ok(res);
    }

    @PostMapping("/logout")
    @ApiMessage("Logout User")
    public ResponseEntity<Void> logoutAccount() throws ExceptMessage{
        Authentication authentication= SecurityContextHolder.getContext().getAuthentication();
        Jwt jwt =(Jwt)authentication.getPrincipal();
        // Clears the refresh token and bumps token_version (revokes every token of this user, all devices).
        this.userservice.logout(jwt.getSubject());
        ResponseCookie deleteSpringCookie = ResponseCookie
                .from("refresh-token-Mini", null)
                .maxAge(0)
                .path("/")
                .build();
        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, deleteSpringCookie.toString())
                .build();
    }
    @PostMapping("/login-google")
    @ResponseBody
    @ApiMessage("Login google")
    public ResponseEntity<ResLoginAuth> loginGoogle(@Valid @RequestBody GoogleToken id_token) throws Exception{
        AuthenticationProvider authenticationProvider =new GoogleLoginProvider(id_token.getCredential());
        return  this.authService.loginByGoogle(authenticationProvider);


    }
    @PostMapping("/session")
    @ResponseBody
    @ApiMessage("Create a user")
    public ResponseEntity<RestLoginDTO> session(
            @RequestBody ReqCreateAccountFromProviderDTO reqCreateAccountFromProviderDTO) throws ExceptMessage{
        Boolean exists = redisTemplate.hasKey("social:" + reqCreateAccountFromProviderDTO.getSessionId());
        if (!exists){
            throw new ExceptMessage("Session not found");
        }

        ResLoginAuth.ResSession dto=(ResLoginAuth.ResSession)redisTemplate.opsForValue().get("social:" +
                reqCreateAccountFromProviderDTO.getSessionId());

        redisTemplate.delete("social:" + reqCreateAccountFromProviderDTO.getSessionId());
        return this.authService.createAccountFromProvider(reqCreateAccountFromProviderDTO,dto);
    }

    @PostMapping("/register/send-otp-register")
    @ResponseBody
    @ApiMessage("OTP sent to email")
    public ResponseEntity<ResOtpSession> sendOtpRegister(@Valid @RequestBody ReqOtpEmailDTO req) throws MessagingException {
        return ResponseEntity.ok(this.authService.sendOtpRegister(req.getEmail()));
    }

    @PostMapping("/register")
    @ResponseBody
    @ApiMessage("Register successful")
    public ResponseEntity<RestLoginDTO> register(@Valid @RequestBody ReqRegisterDTO req) throws ExceptMessage {
        return this.authService.register(req);
    }

    @PostMapping("/login/send-otp-login")
    @ResponseBody
    @ApiMessage("OTP sent to email")
    public ResponseEntity<ResOtpSession> sendOtpLogin(@Valid @RequestBody ReqOtpEmailDTO req) throws MessagingException {
        return ResponseEntity.ok(this.authService.sendOtpLogin(req.getEmail()));
    }

    @PostMapping("/login-mail")
    @ResponseBody
    @ApiMessage("Login successful")
    public ResponseEntity<RestLoginDTO> loginByOtp(@Valid @RequestBody ReqLoginOtpDTO req) throws ExceptMessage {
        return this.authService.loginByOtp(req);
    }

    @PostMapping("/forgot-password")
    @ResponseBody
    @ApiMessage("If this email is registered, you will receive a password reset link")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ReqOtpEmailDTO req) throws MessagingException {
        this.passwordResetService.forgotPassword(req.getEmail());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/guest/send-otp")
    @ResponseBody
    @ApiMessage("Send Email success")
    public ResponseEntity<Void> sendGuestOtp(@Valid @RequestBody ReqGuestSendOtpDTO req) {
        this.guestOtpService.sendOtp(req.getEmail());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/guest/verify-otp")
    @ResponseBody
    @ApiMessage("Verified success")
    public ResponseEntity<RestLoginDTO> verifyGuestOtp(@Valid @RequestBody ReqGuestVerifyOtpDTO req) throws ExceptMessage {
        RestLoginDTO res = this.guestOtpService.verifyOtp(req);
        ResponseCookie springCookie = ResponseCookie
                .from("refresh-token-Mini", res.getAccess_token())
                .maxAge(8640000)
                .httpOnly(true)
                .path("/")
                .build();
        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, springCookie.toString())
                .body(res);
    }

    // Public — đổi code 1 lần nhận được qua ?code=... sau khi Spring Security
    // redirect về FE thành công (xem OAuth2SuccessHandler +
    // AuthService.exchangeOAuth2Code). Không cần Bearer token vì lúc này
    // trình duyệt chưa có access_token nào cả.
    @PostMapping("/oauth2/exchange")
    @ResponseBody
    @ApiMessage("Exchange OAuth2 handoff code")
    public ResponseEntity<ResLoginAuth> exchangeOAuth2(@Valid @RequestBody ReqOAuth2ExchangeDTO req) throws ExceptMessage {
        return this.authService.exchangeOAuth2Code(req.getCode());
    }

    @GetMapping("/password-reset/verify")
    @ResponseBody
    @ApiMessage("Reset token is valid")
    public ResponseEntity<ResPasswordResetVerify> verifyPasswordReset(@RequestParam String token) {
        ResPasswordResetVerify res = this.passwordResetService.verifyToken(token);
        if (!res.isValid()) {
            return ResponseEntity.badRequest().body(res);
        }
        return ResponseEntity.ok(res);
    }
}
