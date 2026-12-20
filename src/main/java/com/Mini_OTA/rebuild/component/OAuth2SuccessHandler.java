package com.Mini_OTA.rebuild.component;

import com.Mini_OTA.rebuild.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {
    @Value("${app.frontend.url}")
    private String frontendUrl;

    private final AuthService authService;

    public OAuth2SuccessHandler(AuthService authService) {
        this.authService = authService;
    }   

    @Override
    public void onAuthenticationSuccess(HttpServletRequest req, HttpServletResponse res, Authentication authentication) throws IOException, ServletException {
        OidcUser googleUser = (OidcUser) authentication.getPrincipal();
        // Read from the ID token claims — getUserInfo() can be null.
        String email = googleUser.getEmail();
        String name = googleUser.getFullName();

        String ref_token = this.authService.loginByGoogleOAuth(email, name);

        ResponseCookie springCookie = ResponseCookie
                .from("refresh-token-Mini", ref_token)
                .maxAge(8640000)
                .httpOnly(true)
                .path("/api/v1")
                .build();
        res.addHeader(HttpHeaders.SET_COOKIE, springCookie.toString());
       // res.sendRedirect(frontendUrl);

        // 1-time code, NOT a token — see AuthService.loginByGoogleOAuth. The FE
        // exchanges it server-to-server for the real session; nothing usable
        // on its own ever sits in the redirect URL or browser history.
        String code = this.authService.loginByGoogleOAuth(email, name);
        String separator = frontendUrl.contains("?") ? "&" : "?";
        res.sendRedirect(frontendUrl + separator + "code=" + URLEncoder.encode(code, StandardCharsets.UTF_8));
    }
}
