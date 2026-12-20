package com.Mini_OTA.rebuild.cache;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

// Used in @Cacheable(condition = "!@cacheBypass.isOn()"): true = skip the cache, read from DB.
@Component("cacheBypass")
public class CacheBypass {
    public static final String HEADER = "X-No-Cache";

    private final boolean enabled;
    private final boolean allowBypass;

    public CacheBypass(@Value("${app.cache.enabled:true}") boolean enabled,
                       @Value("${app.cache.allow-bypass:false}") boolean allowBypass) {
        this.enabled = enabled;
        this.allowBypass = allowBypass;
    }

    public boolean isOn() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return isOn(attrs.getRequest());
        }
        return !enabled;
    }

    public boolean isOn(HttpServletRequest req) {
        if (!enabled) {
            return true;
        }
        if (!allowBypass) {
            return false;
        }
        return "true".equalsIgnoreCase(req.getHeader(HEADER));
    }
}
