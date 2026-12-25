package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.config.RedisConfig;
import com.Mini_OTA.rebuild.domain.response.Province.ResProvinceItemDTO;
import com.Mini_OTA.rebuild.domain.response.Ward.ResWardItemDTO;
import com.Mini_OTA.rebuild.repository.ProvinceRepository;
import com.Mini_OTA.rebuild.repository.WardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocationService {
    private static final Logger log = LoggerFactory.getLogger(LocationService.class);

    private final ProvinceRepository provinceRepository;
    private final WardRepository wardRepository;

    public LocationService(ProvinceRepository provinceRepository, WardRepository wardRepository) {
        this.provinceRepository = provinceRepository;
        this.wardRepository = wardRepository;
    }

    @Cacheable(cacheManager = RedisConfig.REDIS_CACHE_MANAGER, cacheNames = RedisConfig.PROVINCES,
            key = "'all'", condition = "!@cacheBypass.isOn()")
    public List<ResProvinceItemDTO> getProvinces() {
        log.info(">>> Loading provinces from DB");
        return provinceRepository.findAll().stream()
                .map(province -> new ResProvinceItemDTO(province.getId(), province.getName()))
                .toList();
    }

    @Cacheable(cacheManager = RedisConfig.REDIS_CACHE_MANAGER, cacheNames = RedisConfig.WARDS,
            key = "#provinceId", condition = "!@cacheBypass.isOn()", unless = "#result.isEmpty()")
    public List<ResWardItemDTO> getWardsByProvince(String provinceId) {
        log.info(">>> Loading wards of province {} from DB", provinceId);
        return wardRepository.findByProvinceId(provinceId).stream()
                .map(ward -> new ResWardItemDTO(ward.getId(), ward.getName()))
                .toList();
    }

    @CacheEvict(cacheManager = RedisConfig.REDIS_CACHE_MANAGER,
            cacheNames = {RedisConfig.PROVINCES, RedisConfig.WARDS}, allEntries = true)
    public void evictAll() {
        log.info("Location cache cleared (provinces, wards)");
    }
}
