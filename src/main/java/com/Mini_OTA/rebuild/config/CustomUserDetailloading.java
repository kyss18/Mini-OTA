package com.Mini_OTA.rebuild.config;

import com.Mini_OTA.rebuild.domain.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

public class CustomUserDetailloading implements UserDetails {
    User user;
    private Collection<? extends GrantedAuthority> authorities;
    public CustomUserDetailloading(
            User user,
            Collection<? extends GrantedAuthority> authorities) {

        this.user = user;
        this.authorities = authorities;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_USER")
        );
    }
    public User getUser() {
        return user;
    }
    public String getName() {
        return user.getFullName();
    }
    public Long getId() {
        return user.getId();
    }
    public String getEmail() {
        return user.getEmail();
    }
    // users.token_version as loaded from the DB at login (JwtUtils puts it in the "tokenVersion" claim).
    public int getTokenVersion() {
        return user.getTokenVersion();
    }
    // 0 = admin toàn hệ thống (hotel "hệ thống" id=0, xem
    // StartupRunner.seedSystemHotel), != 0 = owner/staff của đúng hotel đó,
    // null = customer (không gán hotel lúc tạo tài khoản — xem
    // UserService.create_user). FE dùng field này để quyết định có cho vào
    // /admin hay không, không cần gọi thăm dò 1 API riêng nữa.
    public Long getHotelId() {
        return user.getHotel() != null ? user.getHotel().getId() : null;
    }
    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getUserName();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

}
