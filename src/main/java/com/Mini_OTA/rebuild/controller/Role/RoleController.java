package com.Mini_OTA.rebuild.controller.Role;

import com.Mini_OTA.rebuild.service.RoleService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.springframework.web.bind.annotation.*;

import javax.management.relation.Role;
import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
public class RoleController {
    private final RoleService roleService;
    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }
    // Create role + assign permissions
    @PostMapping
    @ResponseBody
    @ApiMessage("Create role")
    public Role create() {
        return null;
    }

    // Fetch role by id
    @GetMapping("/{roleId}")
    @ResponseBody
    @ApiMessage("Get role")
    public Role fetchRole() {
        return null;
    }

    // Get all roles
    @GetMapping
    @ResponseBody
    @ApiMessage("Get all roles")
    public List<Role> getAllRoles() {
        return null;
    }

    // Update role information, excluding permissions
    @PatchMapping("/{roleId}")
    @ResponseBody
    @ApiMessage("Update role")
    public Role updateRole() {
        return null;
    }

    // Delete role
    @DeleteMapping("/{roleId}")
    @ResponseBody
    @ApiMessage("Delete role")
    public void deleteRole() {

    }

    // Replace all permissions of a role
    @PutMapping("/{roleId}/permissions")
    @ResponseBody
    @ApiMessage("Replace role permissions")
    public Role replaceRolePermissions() {
        return null;
    }

    // Add permissions without removing existing permissions
    @PostMapping("/{roleId}/permissions")
    @ResponseBody
    @ApiMessage("Add permissions to role")
    public Role addPermissionsToRole() {
        return null;
    }
}
