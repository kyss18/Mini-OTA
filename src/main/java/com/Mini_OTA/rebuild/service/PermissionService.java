package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class PermissionService {
    private final PermissionsRepository permissionsRepository;
    public PermissionService(PermissionsRepository permissionsRepository) {

        this.permissionsRepository = permissionsRepository;
    }
    // Get all permissions
    public List<Permission> getAllPermissions() {
        return null;
    }
    // Get permission by id
    public Permission getPermission(Long id) {
        return null;
    }
    // Get all permissions of a user (through the user's role)
    public List<Permission> getPermissionsByUser(Long userId) {
        return this.permissionsRepository.findAllPermissionsByUser(userId).stream()
                .sorted(Comparator.comparing(Permission::getModule)
                        .thenComparing(Permission::getPermissionName))
                .toList();
    }
}
