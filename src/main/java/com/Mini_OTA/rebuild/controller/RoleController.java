package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.request.Role.RoleCreateRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RolePermissionRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RoleSetDefaultRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RoleUpdateRequest;
import com.Mini_OTA.rebuild.service.crud.RoleCrud;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
public class RoleController {
    private final RoleCrud roleService;
    public RoleController(RoleCrud roleService) {
        this.roleService = roleService;
    }
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_CREATE')")
    @ResponseBody
    @ApiMessage("Create role")
    public Role create(@Valid @RequestBody RoleCreateRequest roleCreateRequest) throws Exception{

        return this.roleService.create(roleCreateRequest);
    }

    @GetMapping("/{roleId}")
    @PreAuthorize("hasAuthority('ROLE_READ')")
    @ResponseBody
    @ApiMessage("Get role")
    public Role fetchRole(@PathVariable("roleId") Long roleId) throws Exception {
        return this.roleService.findById(roleId);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_READ')")
    @ResponseBody
    @ApiMessage("Get all roles")
    public List<Role> getAllRoles() {

        return this.roleService.get_all_role();
    }

    @PatchMapping("/{roleId}")
    @PreAuthorize("hasAuthority('ROLE_UPDATE')")
    @ResponseBody
    @ApiMessage("Update role")
    public Role updateRole(@Valid @RequestBody RoleUpdateRequest roleUpdateRequest,
                           @PathVariable("roleId") Long roleId) throws Exception {
        return this.roleService.update(roleId, roleUpdateRequest);
    }

    @PutMapping("/default")
    @PreAuthorize("hasAuthority('ROLE_UPDATE')")
    @ResponseBody
    @ApiMessage("Set default role")
    public Role setDefaultRole(@Valid @RequestBody RoleSetDefaultRequest roleSetDefaultRequest) throws Exception {
        return this.roleService.set_default_role(roleSetDefaultRequest.getRoleId());
    }

    @DeleteMapping("/{roleId}")
    @PreAuthorize("hasAuthority('ROLE_DELETE')")
    @ResponseBody
    @ApiMessage("Delete role")
    public void deleteRole(@PathVariable("roleId") Long roleId) {
            this.roleService.delete(roleId);
    }

    @PutMapping("/{roleId}/permissions")
    @PreAuthorize("hasAuthority('ROLE_ASSIGN_PERMISSION')")
    @ResponseBody
    @ApiMessage("Replace role permissions")
    public Role replaceRolePermissions(@Valid @RequestBody RolePermissionRequest rolePermissionRequest,
                                       @PathVariable("roleId") Long roleId) throws Exception {
        return this.roleService.replace_role_permission(rolePermissionRequest,roleId);
    }
}
