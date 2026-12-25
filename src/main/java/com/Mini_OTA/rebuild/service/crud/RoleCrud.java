package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.request.Role.RoleCreateRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RolePermissionRequest;
import com.Mini_OTA.rebuild.domain.request.Role.RoleUpdateRequest;
import com.Mini_OTA.rebuild.service.base.CrudService;

import java.util.List;

public interface RoleCrud extends CrudService<Long, RoleCreateRequest, RoleUpdateRequest, Role, Role> {
    List<Role> get_all_role();

    Role set_default_role(Long roleId);

    Role replace_role_permission(RolePermissionRequest request, Long id);
}
