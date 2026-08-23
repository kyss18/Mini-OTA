package com.Mini_OTA.rebuild.domain.request.Role;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class RolePermissionRequest {

    @NotNull(message = "Permission IDs are required")
    private Set<Long> permissionIds;
}
