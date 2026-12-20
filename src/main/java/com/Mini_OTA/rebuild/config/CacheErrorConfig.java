package com.Mini_OTA.rebuild.config;

import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Configuration;

// A cache error (e.g. Redis down) is logged and treated as a miss, so @Cacheable methods fall back to
// the DB instead of failing the request. Default handler would rethrow -> 500.
@Configuration
public class CacheErrorConfig implements CachingConfigurer {
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler(false);
    }
}
