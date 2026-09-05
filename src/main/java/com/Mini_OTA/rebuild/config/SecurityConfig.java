package com.Mini_OTA.rebuild.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.util.Base64;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.OAuth2ResourceServerDsl;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.OAuth2ProtectedResourceMetadataFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.context.request.async.WebAsyncManagerIntegrationFilter;
import org.springframework.security.web.csrf.CsrfFilter;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import static com.Mini_OTA.rebuild.util.JwtUtils.JWT_ALGORITHM;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private final TestFilter TestFilter;
    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/v1/users",
            "/api/v1/users/**",
            "/api/v1/auth/login-google",
            "/api/v1/auth/login",
            "/api/v1/auth/login-google2",
            "/api/v1/auth/session/**",
            "/api/v1/hotels/*/thumbnail",
            "/api/v1/rooms/*/thumbnail",
            "/oauth2/**",
            "/login/oauth2/**"
    };
    @Value("${project.jwt.base64-secret}")
    private String jwtKey;
    @Value("${project.jwt.access-token-validity-in-seconds}")
    private long exp;

    public SecurityConfig(TestFilter testFilter) {
        TestFilter = testFilter;

    }

    @Bean
    public PasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }
    private SecretKey getSecretKey() {
        byte[] keyBytes = Base64.from(jwtKey).decode();
        return new SecretKeySpec(keyBytes, 0, keyBytes.length,
                JWT_ALGORITHM.getName());
    }
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(getSecretKey()));
    }
    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withSecretKey(
                getSecretKey()).macAlgorithm(JWT_ALGORITHM).build();
        return token -> {
            try {
                return jwtDecoder.decode(token);
            } catch (Exception e) {
                System.out.println(">>> JWT error: " + e.getMessage());
                throw e;
            }
        };
    }
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,CustomAuthenticationEntryPoint customAuthenticationEntryPoint,
                                           CustomJwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(
                        authz -> authz.requestMatchers(PUBLIC_ENDPOINTS).permitAll().anyRequest()
                                .authenticated())
                .oauth2Login(oauth->oauth
                                .successHandler((req,res,authentication)->{
                                    OidcUser googleUser =

                                            (OidcUser) authentication.getPrincipal();
                                googleUser.getAttributes();
                                    String email = googleUser.getEmail();

                                    String name = googleUser.getFullName();

                                    // Tạm thời giả JWT để test response trước

                                    String token = "test-jwt-123";

                                    res.setContentType("application/json");

                                    res.setCharacterEncoding("UTF-8");

                                    res.getWriter().write("""

            {

                "email": "%s",

                "name": "%s",

                "accessToken": "%s",

                "tokenType": "Bearer"

            }

            """.formatted(email, name, token));

                                })

                                .failureHandler((req, res, exception) -> {

                                    res.setStatus(401);

                                    res.setContentType("application/json");

                                    res.getWriter().write("""

            {

                "message": "Google login failed"

            }

            """);
                })
                                .failureHandler((req,res,ex)->{
                                    res.sendRedirect("https://youtube.com");
                                })
                )
                .oauth2ResourceServer((oauth2) -> oauth2.jwt(jwt->
                                jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                .authenticationEntryPoint(customAuthenticationEntryPoint))
                .addFilterAfter(TestFilter, WebAsyncManagerIntegrationFilter.class)
                // exceptions -> exceptions
                // .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint()) //401
                // .accessDeniedHandler(new BearerTokenAccessDeniedHandler())) //403

                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED));

        return http.build();
    }
}
