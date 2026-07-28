package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.LoginDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {
    @Autowired
    private PasswordEncoder passwordEncoder;
    private  final UserService userService;
    public AuthService(UserService userService) {
        this.userService = userService;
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
}
