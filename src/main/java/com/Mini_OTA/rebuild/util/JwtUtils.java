package com.Mini_OTA.rebuild.util;

import com.Mini_OTA.rebuild.config.CustomUserDetailloading;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Auth.ResPrincipal;
import com.Mini_OTA.rebuild.domain.response.Auth.RestLoginDTO;
import com.nimbusds.jose.JWSHeader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;


@Component
@Service
public class JwtUtils {
    private final JwtEncoder jwtEncoder;

    public JwtUtils(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }
    public static final MacAlgorithm JWT_ALGORITHM = MacAlgorithm.HS512;
    @Value("${project.jwt.base64-secret}")
    private String jwtKey;
    @Value("${project.jwt.access-token-validity-in-seconds}")
    private long exp;

    public String createAccessToken(Authentication authentication) {
        Instant now = Instant.now();
        Instant validity = now.plus(this.exp, ChronoUnit.SECONDS);
        // getName
        CustomUserDetailloading userDetailloading = (CustomUserDetailloading) authentication.getPrincipal();
        // @formatter:off
        //create payload
        RestLoginDTO.UserLogin restLoginDTO=new RestLoginDTO.UserLogin(userDetailloading.getId(),userDetailloading.getEmail(),userDetailloading.getName());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(validity)
                .subject(userDetailloading.getEmail())
                .claim("role", userDetailloading.getRole()) //extra content
                .claim("user", restLoginDTO)
                .build();

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }
    public ResPrincipal getPrincipal(Authentication authentication) {
        CustomUserDetailloading principal =

                (CustomUserDetailloading) authentication.getPrincipal();
        return new ResPrincipal(principal.getId(),principal.getEmail(),principal.getName());
    }
}
