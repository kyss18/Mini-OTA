package com.Mini_OTA.rebuild.config;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.cache.AuthUserSnapshot;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Builds the authorities for a verified JWT. Reads auth:user:{id} -> roleId, then auth:role:{roleId}
// -> permission names, both from Redis (DB only on a cache miss, see AuthCacheService).
@Component
public class CustomJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final AuthCacheService authCacheService;

    public CustomJwtAuthenticationConverter(AuthCacheService authCacheService) {
        this.authCacheService = authCacheService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt value) {
        Map<String, Object> userClaim = value.getClaim("user");
        Long id = Long.valueOf(userClaim.get("id").toString());

        // Unknown user -> no authorities (same as before: the old query returned an empty set).
        Set<String> permissions = authCacheService.getUser(id)
                .map(AuthUserSnapshot::roleId)
                .map(authCacheService::getRolePermissions)
                .orElse(Set.of());
        Set<GrantedAuthority> authorities = permissions.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
        return new JwtAuthenticationToken(value, authorities);
    }
}
