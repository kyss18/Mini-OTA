package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.LoginDTO;
import com.Mini_OTA.rebuild.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {
    @Autowired
    private PasswordEncoder passwordEncoder;
    private  final UserService userService;
    private final UserRepository userRepository;
    public AuthService(UserService userService, UserRepository userRepository) {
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
}
