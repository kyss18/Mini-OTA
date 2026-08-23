package com.Mini_OTA.rebuild.domain.request.Role;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class RoleCreateRequest {

    @NotBlank(message = "Role name is required")
    private String roleName;

    private String description;

    @NotNull(message = "Level is required")
    @Min(value = 1, message = "Level must be greater than 0")
    private Integer level;

    @NotNull(message = "Permission IDs are required")
    private Set<Long> permissionIds;
}
