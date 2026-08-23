package com.Mini_OTA.rebuild.config;

import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;


import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
@Component
public class CustomJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final PermissionsRepository permissionsRepository;
    public CustomJwtAuthenticationConverter(PermissionsRepository permissionsRepository) {
        this.permissionsRepository = permissionsRepository;
    }
    @Override
    public AbstractAuthenticationToken convert(Jwt value) {
        Map<String,Object> claims =(Map<String,Object>)value.getClaims();
        Map<String,Object> get_claim=(Map<String,Object>)claims.get("user");
        Object id_claim=get_claim.get("id");
        Long id=Long.valueOf(id_claim.toString());
        //caching permission comming soom
        Set<Permission> permissionSet_user=this.permissionsRepository.findAllPermissionsByUser(id);
        Set<GrantedAuthority> permission_authorize=permissionSet_user.stream()
                .map(Permission::getPermissionName)
                    .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
        return new JwtAuthenticationToken(value, permission_authorize);
    }

}
