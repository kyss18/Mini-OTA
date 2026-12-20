package com.Mini_OTA.rebuild.config;

import com.Mini_OTA.rebuild.domain.response.Province.ResProvinceItemDTO;
import com.Mini_OTA.rebuild.domain.response.Ward.ResWardItemDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.BatchStrategies;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.List;

@Configuration
public class RedisConfig {
    // @Cacheable(cacheManager = REDIS_CACHE_MANAGER, ...) stores in Redis; without it @Cacheable goes to
    // the @Primary Caffeine manager (CacheConfig).
    public static final String REDIS_CACHE_MANAGER = "cacheManager";
    // Provinces / wards (LocationService). Keys: location:provinces:all, location:wards:{provinceId}.
    public static final String PROVINCES = "provinces";
    public static final String WARDS = "wards";

    private ObjectMapper redisObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL
        );
        return mapper;
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer(redisObjectMapper()));

        return template;
    }

    @Bean(REDIS_CACHE_MANAGER)
    public RedisCacheManager cacheManager(RedisConnectionFactory factory,
                                          @Value("${app.location-cache.ttl:24h}") Duration locationTtl) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(new GenericJackson2JsonRedisSerializer(redisObjectMapper())));

        // SCAN (not KEYS) for @CacheEvict(allEntries = true).
        RedisCacheWriter writer = RedisCacheWriter.nonLockingRedisCacheWriter(factory, BatchStrategies.scan(100));
        return RedisCacheManager.builder(writer)
                .cacheDefaults(config)
                .withCacheConfiguration(PROVINCES, locationCache(locationTtl, ResProvinceItemDTO.class))
                .withCacheConfiguration(WARDS, locationCache(locationTtl, ResWardItemDTO.class))
                .build();
    }

    // Typed serializer -> plain JSON list (no @class), readable in redis-cli and safe for List.of()/toList() results.
    private RedisCacheConfiguration locationCache(Duration ttl, Class<?> itemType) {
        // Jackson 3 (tools.jackson) — the Jackson 2 serializers are deprecated in Spring Data Redis 4.
        tools.jackson.databind.json.JsonMapper mapper = tools.jackson.databind.json.JsonMapper.builder().build();
        tools.jackson.databind.JavaType listType = mapper.getTypeFactory().constructCollectionType(List.class, itemType);
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .computePrefixWith(cacheName -> "location:" + cacheName + ":")
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new JacksonJsonRedisSerializer<>(mapper, listType)));
    }
    @Bean
    public StringRedisTemplate stringRedisTemplate(
            RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }
}
