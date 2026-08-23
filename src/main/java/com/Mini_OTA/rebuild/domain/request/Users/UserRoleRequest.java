package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class UserRoleRequest {

    @NotNull(message = "Role IDs are required")
    private Set<Long> roleIds;
}
