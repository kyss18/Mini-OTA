package com.Mini_OTA.rebuild.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
@Service
public class AuthorizeUtil {
    public boolean check_role_all(String permissionName){
        Authentication authentication= SecurityContextHolder.getContext().getAuthentication();
        Collection<? extends GrantedAuthority> authorities= authentication.getAuthorities();
        List<String> permissions=authorities.stream().map(GrantedAuthority::getAuthority).toList();
        return permissions.contains(permissionName);
        //Set<String> permission=
    }
}
