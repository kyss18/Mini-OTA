package com.Mini_OTA.rebuild.cache;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class CacheTrackingPostProcessor implements BeanPostProcessor {
    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof CacheManager manager && !(bean instanceof TrackingCacheManager)) {
            return new TrackingCacheManager(manager);
        }
        return bean;
    }
}
