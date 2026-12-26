package com.Mini_OTA.rebuild.config;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.component.OAuth2FailureHandler;
import com.Mini_OTA.rebuild.component.OAuth2SuccessHandler;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.util.Base64;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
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
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.oauth2.server.resource.web.OAuth2ProtectedResourceMetadataFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.context.request.async.WebAsyncManagerIntegrationFilter;
import org.springframework.security.web.csrf.CsrfFilter;

import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import static com.Mini_OTA.rebuild.util.JwtUtils.JWT_ALGORITHM;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private final TestFilter TestFilter;
    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/v1/dev/**",
            "/error",
            "/api/v1/users",
            "/api/v1/users/**",
            "/api/v1/auth/login-google",
            "/api/v1/auth/login",
            "/api/v1/auth/login-google2",
            "/api/v1/auth/session/**",
            "/api/v1/auth/register",
            "/api/v1/auth/register/send-otp-register",
            "/api/v1/auth/login/send-otp-login",
            "/api/v1/auth/login-mail",
            "/api/v1/auth/password-reset/verify",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/oauth2/exchange",
            "/api/v1/auth/refresh",
            "/api/v1/hotels/*/thumbnail",
            "/api/v1/rooms/*/thumbnail",
            "/oauth2/**",
            "/login/oauth2/**",
            "/api/v1/payment/**",
            "/api/v1/auth/guest/verify-otp",
            "/error",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs",
            "/v3/api-docs/**",
    };

    private static final String[] PUBLIC_GET_ENDPOINTS = {
            "/api/v1/hotels",
            "/api/v1/hotels/*",
            "/api/v1/rooms/*",
            "/api/v1/amenity",
            "/api/v1/view",
            "/api/v1/hotels/*/room-types",
            "/api/v1/room-types/*",
            "/api/v1/hotels/*/reviews",
            "/api/v1/rooms/*/reviews",
            "/api/v1/hotel/*/rooms",
            "/api/v1/reviews/*",
            "/api/v1/provinces",
            "/api/v1/wards/provinces/*",
            "/api/v1/bookings/lookup",
            "/api/v1/media",
            "/api/v1/payment/*"

    };

    private static final String[] PUBLIC_POST_ENDPOINTS = {
            "/api/v1/bookings",
            "/api/v1/rooms/unavailable-ranges",
            "/api/v1/payment/webhook",
            "/api/v1/payment/create-payment-intent",
            "/api/v1/payments/*/sync",
            "/api/v1/auth/guest/send-otp",
            "/api/v1/auth/guest/verify-otp",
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
    @Value("${app.cors.allowed-origins}")
    private List<String> corsAllowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(corsAllowedOrigins.stream()
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList());

        configuration.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));

        configuration.setAllowedHeaders(List.of("*"));

        configuration.setAllowCredentials(true);

        CorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        ((UrlBasedCorsConfigurationSource) source)
                .registerCorsConfiguration("/**", configuration);

        return source;
    }
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,CustomAuthenticationEntryPoint customAuthenticationEntryPoint,
                                           CustomJwtAuthenticationConverter jwtAuthenticationConverter,
                                           OAuth2SuccessHandler oAuth2SuccessHandler,
                                           OAuth2FailureHandler oAuth2FailureHandler,
                                           AuthCacheService authCacheService,
                                           ObjectMapper objectMapper) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(
                        authz -> authz
                                .requestMatchers(HttpMethod.GET, "/api/v1/rooms/me").authenticated()
                                .requestMatchers("/api/manager/**").authenticated()
                                .requestMatchers(HttpMethod.GET, PUBLIC_GET_ENDPOINTS).permitAll()
                                .requestMatchers(HttpMethod.POST, PUBLIC_POST_ENDPOINTS).permitAll()
                                .requestMatchers(PUBLIC_ENDPOINTS).permitAll().anyRequest()
                                .authenticated())
                .oauth2Login(oauth->oauth
                                .successHandler(oAuth2SuccessHandler)
                                .failureHandler(oAuth2FailureHandler)
                )
                .oauth2ResourceServer((oauth2) -> oauth2.jwt(jwt->
                                jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                .authenticationEntryPoint(customAuthenticationEntryPoint))
                .addFilterAfter(TestFilter, WebAsyncManagerIntegrationFilter.class)
                .addFilterAfter(new PasswordChangeRequiredFilter(authCacheService, objectMapper), BearerTokenAuthenticationFilter.class)

                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED));

        return http.build();
    }
}
