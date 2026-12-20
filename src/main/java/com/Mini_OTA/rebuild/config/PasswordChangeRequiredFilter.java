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
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

// Runs right after the Bearer token was verified (signature + expiry). Checks, in order:
//   1. not a JWT authentication -> pass through;
//   2. auth:user snapshot missing, or the token's "tokenVersion" claim missing / different from the
//      snapshot's tokenVersion -> 401 TOKEN_REVOKED (applies to every path, whitelisted or not);
//   3. requirePasswordChange and the request is not one of the endpoints needed to finish the forced
//      change -> 403 PASSWORD_CHANGE_REQUIRED;
//   4. otherwise pass through.
// Deliberately not a @Component: SecurityConfig creates it, so it isn't also registered as a plain servlet filter.
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {
    private static final Set<String> ALLOWED_POST_PATHS = Set.of(
            "/api/v1/users/me/password-change-session",
            "/api/v1/users/me/password-change-forced",
            "/api/v1/auth/logout"
    );
    private static final Set<String> ALLOWED_GET_PATHS = Set.of(
            "/api/v1/auth/me"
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
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            filterChain.doFilter(request, response);
            return;
        }

        Jwt jwt = jwtAuth.getToken();
        Long userId = userId(jwt);
        // Redis HIT: CustomJwtAuthenticationConverter just loaded auth:user:{id} for this request.
        Optional<AuthUserSnapshot> snapshot = userId == null ? Optional.empty() : this.authCacheService.getUser(userId);
        Integer tokenVersion = JwtUtils.getTokenVersion(jwt);
        if (snapshot.isEmpty() || tokenVersion == null
                || !Objects.equals(tokenVersion, snapshot.get().tokenVersion())) {
            writeError(response, HttpStatus.UNAUTHORIZED, "TOKEN_REVOKED",
                    "Your session has been revoked. Please log in again.");
            return;
        }

        if (snapshot.get().requirePasswordChange() && !isAllowed(request)) {
            writeError(response, HttpStatus.FORBIDDEN, "PASSWORD_CHANGE_REQUIRED",
                    "You must change your password before continuing.");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private static Long userId(Jwt jwt) {
        Object userClaim = jwt.getClaims().get("user");
        if (!(userClaim instanceof Map<?, ?> user) || user.get("id") == null) {
            return null;
        }
        try {
            return Long.valueOf(user.get("id").toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Project envelope: {"statuscode":..,"error":..,"message":..,"data":null}
    private void writeError(HttpServletResponse response, HttpStatus status, String error, String message) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("statuscode", status.value());
        body.put("error", error);
        body.put("message", message);
        body.put("data", null);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getWriter(), body);
    }

    private boolean isAllowed(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String method = request.getMethod();
        return ("POST".equals(method) && ALLOWED_POST_PATHS.contains(path))
                || ("GET".equals(method) && ALLOWED_GET_PATHS.contains(path));
    }
}
