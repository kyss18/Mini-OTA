package com.Mini_OTA.rebuild.filter;

import com.Mini_OTA.rebuild.cache.CacheBypass;
import com.Mini_OTA.rebuild.cache.CacheStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// One log line per request: "{METHOD} {URI?query} | {status} | cache={cache} | {ms} ms".
// Ordered right after QueryMethodFilter so it wraps Spring Security too (401/403 are logged).
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class TimingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(TimingFilter.class);

    private final CacheBypass cacheBypass;

    public TimingFilter(CacheBypass cacheBypass) {
        this.cacheBypass = cacheBypass;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.equals("/favicon.ico");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            String query = request.getQueryString();
            String uri = query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
            log.info("{} {} | {} | cache={} | {} ms",
                    request.getMethod(), uri, response.getStatus(), cacheColumn(request), ms);
        }
    }

    private String cacheColumn(HttpServletRequest request) {
        if (cacheBypass.isOn(request)) {
            return "BYPASS";
        }
        Object status = request.getAttribute(CacheStatus.ATTRIBUTE);
        return status == null ? "-" : status.toString();
    }
}
