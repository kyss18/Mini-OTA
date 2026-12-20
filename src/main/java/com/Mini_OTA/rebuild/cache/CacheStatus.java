package com.Mini_OTA.rebuild.cache;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

// Records cache HIT/MISS on the current request (attribute "cache.status") for TimingFilter.
public final class CacheStatus {
    public static final String ATTRIBUTE = "cache.status";

    private CacheStatus() {
    }

    public static void mark(String cacheName, boolean hit) {
        mark(cacheName + (hit ? ":HIT" : ":MISS"));
    }

    public static void mark(String status) {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return;
        }
        Object current = attrs.getAttribute(ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        String value = current == null ? status : current + "," + status;
        attrs.setAttribute(ATTRIBUTE, value, RequestAttributes.SCOPE_REQUEST);
    }
}
