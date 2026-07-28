package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.config.CustomUserDetailloading;
import com.Mini_OTA.rebuild.config.SecurityConfig;
import com.Mini_OTA.rebuild.domain.User;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;


import java.util.Collections;

@Component("userDetailsService")
public class UserDetailCustom implements UserDetailsService{
    private final SecurityConfig securityconfig;
    private final UserService userservice;
    public UserDetailCustom(UserService userservice, SecurityConfig securityconfig){
        this.userservice=userservice;
        this.securityconfig = securityconfig;
    }
    
    
    @Override
    public UserDetails loadUserByUsername(String email) throws BadCredentialsException {
        // TODO Auto-generated method stub
        User user2 = this.userservice.getUser_by_email(email);
         if (user2 == null) {
        throw new BadCredentialsException("Email and password incorrect");
    }
        // return new User(
        //         user2.getName(),
        //         user2.getPassword(),
        //         Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")));
        //get name
        return new CustomUserDetailloading(user2,Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")));
    }
    
}
