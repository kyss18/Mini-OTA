package com.Mini_OTA.rebuild.controller.Role;

import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.service.PermissionService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/permissions")
public class PermissionController {
    private final PermissionService permissionService;
    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }
    // Get all permissions
    @GetMapping
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    @ResponseBody
    @ApiMessage("Get all permissions")
    public List<Permission> getAllPermissions() {
        return null;
    }

    // Get permission by id
    @GetMapping("/{permissionId}")
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    @ResponseBody
    @ApiMessage("Get permission")
    public com.Mini_OTA.rebuild.domain.Permission getPermission() {
        return null;
    }
}
