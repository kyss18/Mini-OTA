package com.Mini_OTA.rebuild.component;

import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
@Component
public class OAuth2FailureHandler implements AuthenticationFailureHandler {
    @Value("${app.frontend.login-failed-url}")
    private String loginFailedUrl;

    @Override
    public void onAuthenticationFailure(HttpServletRequest req, HttpServletResponse res, AuthenticationException exception) throws IOException, ServletException {
        res.sendRedirect(loginFailedUrl);
    }
}
