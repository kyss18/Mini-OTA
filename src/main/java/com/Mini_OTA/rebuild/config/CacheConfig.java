package com.Mini_OTA.rebuild.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

// Local in-memory cache for seeded, read-only data. @Primary so @Cacheable never resolves to the
// RedisCacheManager from RedisConfig (Redis stays OTP-only). @EnableCaching is on RebuildApplication.
@Configuration
public class CacheConfig {
    public static final String PERMISSIONS = "permissions";
    public static final String PERMISSION_BY_ID = "permissionById";

    @Bean
    @Primary
    public CacheManager caffeineCacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        // No expiry: permissions are seeded and only change on deploy; a restart clears the cache.
        manager.registerCustomCache(PERMISSIONS, Caffeine.newBuilder().build());
        manager.registerCustomCache(PERMISSION_BY_ID, Caffeine.newBuilder().build());
        return manager;
    }
}
