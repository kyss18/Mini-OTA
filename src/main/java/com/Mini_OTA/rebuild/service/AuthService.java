package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.request.Auth.ReqCreateAccountFromProviderDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.ResLoginAuth;
import com.Mini_OTA.rebuild.domain.User;

import com.Mini_OTA.rebuild.domain.request.LoginDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.RestLoginDTO;
import com.Mini_OTA.rebuild.interFace.AuthenticationProvider;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.RoleEnum;
import com.Mini_OTA.rebuild.util.constant.StatusAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {
    private final RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private  final UserService userService;
    private final UserRepository userRepository;
    @Autowired
    private AuthenticationManager authenticationManager;

    public AuthService(RedisTemplate<String, Object> redisTemplate, JwtUtils jwtUtils, UserService userService, UserRepository userRepository) {
        this.redisTemplate = redisTemplate;
        this.jwtUtils = jwtUtils;
        this.userService = userService;
        this.userRepository = userRepository;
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
            user.setRefreshToken(refToken);
            this.userRepository.save(user);
        }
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
}
