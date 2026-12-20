package com.Mini_OTA.rebuild.util;

import com.Mini_OTA.rebuild.config.CustomUserDetailloading;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.response.Auth.ResPrincipal;
import com.Mini_OTA.rebuild.domain.response.Auth.RestLoginDTO;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.Key;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;
import java.util.Optional;


@Component
@Service
public class JwtUtils {
    private final JwtEncoder jwtEncoder;

    public JwtUtils(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }
    public static final MacAlgorithm JWT_ALGORITHM = MacAlgorithm.HS512;
    // Claim carrying users.token_version in every access and refresh token (JWT revocation).
    public static final String TOKEN_VERSION_CLAIM = "tokenVersion";
    @Value("${project.jwt.base64-secret}")
    private String jwtKey;
    @Value("${project.jwt.access-token-validity-in-seconds}")
    private long accessTokenValidityInSeconds;
    @Value("${project.jwt.refresh-token-validity-in-seconds}")
    private long refreshTokenValidityInSeconds;
    public String guestToken(String emailVerified) {
        Instant now = Instant.now();
        Instant validity = now.plus(this.accessTokenValidityInSeconds, ChronoUnit.SECONDS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(validity)
                .subject(emailVerified)
                .claim("role", "GUEST") //extra content
                .build();
        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }

    public static Optional<String> getCurrentUserLogin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            return Optional.ofNullable(jwt.getSubject());
        }
        return Optional.empty();
    }
    public static Long getIdUserLogin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Jwt principal = (Jwt) authentication.getPrincipal();
        Object user = principal.getClaim("user");
        Map<String, Object  > userMap = (Map<String, Object>) user;
        Object id = userMap.get("id");
        Long idUser = Long.valueOf(id.toString());
        return idUser;
    }
    public String createAccessToken(Authentication authentication) {
        Instant now = Instant.now();
        Instant validity = now.plus(this.accessTokenValidityInSeconds, ChronoUnit.SECONDS);
        // getName
        CustomUserDetailloading userDetailloading = (CustomUserDetailloading) authentication.getPrincipal();
        // @formatter:off
        //create payload
        RestLoginDTO.UserLogin restLoginDTO=new RestLoginDTO.UserLogin(userDetailloading.getId(),userDetailloading.getEmail(),userDetailloading.getName());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(validity)
                .subject(userDetailloading.getEmail())
                //extra content
                .claim("user", restLoginDTO)
                .claim(TOKEN_VERSION_CLAIM, userDetailloading.getTokenVersion())
                .build();

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }

    public String createRefToken(Authentication authentication) {
        Instant now = Instant.now();
        Instant validity = now.plus(this.refreshTokenValidityInSeconds, ChronoUnit.SECONDS);
        // getName
        CustomUserDetailloading userDetailloading = (CustomUserDetailloading) authentication.getPrincipal();
        // @formatter:off
        //create payload
        RestLoginDTO.UserLogin restLoginDTO=new RestLoginDTO.UserLogin(userDetailloading.getId(),userDetailloading.getEmail(),userDetailloading.getName());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(validity)
                .subject(userDetailloading.getEmail())
                .claim("user", restLoginDTO)
                .claim(TOKEN_VERSION_CLAIM, userDetailloading.getTokenVersion())
                .build();

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }
    public ResPrincipal getPrincipal(Authentication authentication) {
        CustomUserDetailloading principal =

                (CustomUserDetailloading) authentication.getPrincipal();
        return new ResPrincipal(principal.getId(),principal.getEmail(),principal.getName(),principal.getHotelId());
    }
    public String createAccessToken(User user) {
        Instant now = Instant.now();
        Instant validity = now.plus(this.accessTokenValidityInSeconds, ChronoUnit.SECONDS);
        // getName
        //create payload
        RestLoginDTO.UserLogin restLoginDTO=new RestLoginDTO.UserLogin(user.getId(),user.getEmail(),user.getUserName());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(validity)
                .subject(user.getEmail())
                .claim("user", restLoginDTO)
                .claim(TOKEN_VERSION_CLAIM, user.getTokenVersion())
                .build();

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }
    public String createRefToken(User user) {
        Instant now = Instant.now();
        Instant validity = now.plus(this.accessTokenValidityInSeconds, ChronoUnit.SECONDS);
        // getName
        //create payload
        RestLoginDTO.UserLogin restLoginDTO=new RestLoginDTO.UserLogin(user.getId(),user.getEmail(),user.getUserName());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(validity)
                .subject(user.getEmail())
                .claim("role", "Role-user") //extra content
                .claim("user", restLoginDTO)
                .claim(TOKEN_VERSION_CLAIM, user.getTokenVersion())
                .build();

        JwsHeader jwsHeader = JwsHeader.with(JWT_ALGORITHM).build();
        return this.jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }
    private SecretKey getSecretKey() {
        byte[] keyBytes = Base64.from(jwtKey).decode();
        return new SecretKeySpec(keyBytes, 0, keyBytes.length,
                JWT_ALGORITHM.getName());
    }
    // "tokenVersion" claim as an Integer (JSON numbers may decode as Long/Integer/Double); null if missing
    // or not a whole number.
    public static Integer getTokenVersion(Jwt jwt) {
        if (jwt == null) {
            return null;
        }
        Object raw = jwt.getClaims().get(TOKEN_VERSION_CLAIM);
        if (raw instanceof Number number) {
            double d = number.doubleValue();
            if (d == Math.rint(d) && d >= Integer.MIN_VALUE && d <= Integer.MAX_VALUE) {
                return (int) d;
            }
        }
        return null;
    }
    public Jwt checkRefValid (String refToken){
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withSecretKey(
                getSecretKey()).macAlgorithm(JWT_ALGORITHM).build();

        try {
            return  jwtDecoder.decode(refToken);
        } catch (Exception e) {
            System.out.println(">>> JWT error: " + e.getMessage());
            throw e;
        }
    };
}
