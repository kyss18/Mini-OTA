package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import org.springframework.stereotype.Service;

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
}
