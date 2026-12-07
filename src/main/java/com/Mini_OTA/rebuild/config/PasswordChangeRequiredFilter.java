package com.Mini_OTA.rebuild.config;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.cache.AuthUserSnapshot;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

// Runs right after the Bearer token was verified (signature + expiry). A user an admin flagged with
// requirePasswordChange may only reach the endpoints needed to finish the forced change.
// Deliberately not a @Component: SecurityConfig creates it, so it isn't also registered as a plain servlet filter.
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {
    private static final Set<String> ALLOWED_POST_PATHS = Set.of(
            "/api/v1/users/me/password-change-session",
            "/api/v1/users/me/password-change-forced",
            "/api/v1/auth/logout"
    );

    private final AuthCacheService authCacheService;
    private final ObjectMapper mapper;

    public PasswordChangeRequiredFilter(AuthCacheService authCacheService, ObjectMapper mapper) {
        this.authCacheService = authCacheService;
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth) || isAllowed(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        Map<String, Object> userClaim = jwtAuth.getToken().getClaim("user");
        Long userId = Long.valueOf(userClaim.get("id").toString());
        // Redis HIT: CustomJwtAuthenticationConverter just loaded auth:user:{id} for this request.
        boolean mustChange = this.authCacheService.getUser(userId)
                .map(AuthUserSnapshot::requirePasswordChange)
                .orElse(false);
        if (!mustChange) {
            filterChain.doFilter(request, response);
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpStatus.FORBIDDEN.value());
        body.put("code", "PASSWORD_CHANGE_REQUIRED");
        body.put("message", "You must change your password before continuing.");
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getWriter(), body);
    }

    private boolean isAllowed(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return "POST".equals(request.getMethod()) && ALLOWED_POST_PATHS.contains(path);
    }
}
