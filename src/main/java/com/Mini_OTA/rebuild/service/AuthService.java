package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.response.Auth.ResLoginAuth;
import com.Mini_OTA.rebuild.domain.User;

import com.Mini_OTA.rebuild.domain.request.LoginDTO;
import com.Mini_OTA.rebuild.domain.response.Auth.ResLoginSession;
import com.Mini_OTA.rebuild.provider.GoogleLoginProvider;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.StatusAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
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
    public ResLoginAuth loginByGoogle(GoogleLoginProvider authProvider) throws Exception{
        Map<String,Object> stringObjectMap= (Map<String, Object>) authProvider.authenticate();
        Optional<User> optionalUser=this.userService.findByEmail(stringObjectMap.get("email").toString());
        if (optionalUser.isPresent()){
            User user=optionalUser.get();
            ResLoginAuth resLoginAuth=new ResLoginAuth();
            String access_Token= this.jwtUtils.createAccessToken(user);
            resLoginAuth.setAccessToken(access_Token);
            resLoginAuth.setStatus(StatusAccount.LOGIN_SUCCESS);
            return resLoginAuth;
        }
        else{
            String sessionId = UUID.randomUUID().toString();
            ResLoginAuth googleDTO=new ResLoginAuth();
            googleDTO.setEmail(stringObjectMap.get("email").toString());
            googleDTO.setName(stringObjectMap.get("name").toString());
            googleDTO.setSessionId(sessionId);

            redisTemplate.opsForValue().set(

                    "social:" + sessionId,

                    stringObjectMap.get("email").toString(),

                    Duration.ofMinutes(10)

            );
            return googleDTO;
        }




    }
}
