package com.Mini_OTA.rebuild.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// Dev-only: lets clients call endpoints with the HTTP QUERY method (a safe
// "GET with a body"). Spring 7.0.x has no RequestMethod.QUERY / @QueryMapping,
// so a QUERY request is passed on as POST and handled by a @PostMapping.
// Runs first: Spring Security's StrictHttpFirewall rejects non-standard methods.
@Component
@Profile("dev")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class QueryMethodFilter extends OncePerRequestFilter {
    private static final String QUERY = "QUERY";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!QUERY.equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        filterChain.doFilter(new HttpServletRequestWrapper(request) {
            @Override
            public String getMethod() {
                return "POST";
            }
        }, response);
    }
}
