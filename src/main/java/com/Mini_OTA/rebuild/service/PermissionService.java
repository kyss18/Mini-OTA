package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.config.CacheConfig;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.response.Permission.ResPermissionDTO;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class PermissionService {
    private static final Logger log = LoggerFactory.getLogger(PermissionService.class);

    private final PermissionsRepository permissionsRepository;
    public PermissionService(PermissionsRepository permissionsRepository) {

        this.permissionsRepository = permissionsRepository;
    }
    // Get all permissions — seeded and read-only, so cached (Caffeine) without expiry.
    @Cacheable(value = CacheConfig.PERMISSIONS, key = "'all'", condition = "!@cacheBypass.isOn()")
    @Transactional(readOnly = true)
    public List<ResPermissionDTO> getAllPermissions() {
        log.info(">>> Loading permissions from DB");
        return this.permissionsRepository.findAll().stream()
                .sorted(Comparator.comparing(Permission::getModule)
                        .thenComparing(Permission::getPermissionName))
                .map(PermissionService::toDto)
                .toList();
    }
    // Get permission by id — "not found" throws, and exceptions are never cached.
    @Cacheable(value = CacheConfig.PERMISSION_BY_ID, key = "#id", condition = "!@cacheBypass.isOn()")
    @Transactional(readOnly = true)
    public ResPermissionDTO getPermission(Long id) {
        log.info(">>> Loading permission {} from DB", id);
        Permission permission = this.permissionsRepository.findById(id)
                .orElseThrow(() -> new NotFound("Permission not found"));
        return toDto(permission);
    }
    // Get all permissions of a user (through the user's role)
    public List<Permission> getPermissionsByUser(Long userId) {
        return this.permissionsRepository.findAllPermissionsByUser(userId).stream()
                .sorted(Comparator.comparing(Permission::getModule)
                        .thenComparing(Permission::getPermissionName))
                .toList();
    }

    private static ResPermissionDTO toDto(Permission permission) {
        return new ResPermissionDTO(permission.getId(), permission.getPermissionName(), permission.getModule());
    }
}
