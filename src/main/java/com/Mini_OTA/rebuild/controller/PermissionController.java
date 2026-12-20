package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.response.Permission.ResPermissionDTO;
import com.Mini_OTA.rebuild.service.PermissionService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/permissions")
@Tag(name = "Permissions", description = "Read-only, system-seeded permissions (cached)")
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
    @Operation(summary = "List all permissions")
    public List<ResPermissionDTO> getAllPermissions() {
        return this.permissionService.getAllPermissions();
    }

    // Get permission by id
    @GetMapping("/{permissionId}")
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    @ResponseBody
    @ApiMessage("Get permission")
    @Operation(summary = "Get a permission by id")
    public ResPermissionDTO getPermission(@PathVariable("permissionId") Long id) {
        return this.permissionService.getPermission(id);
    }
}
