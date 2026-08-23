package com.Mini_OTA.rebuild.domain.request.Role;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoleUpdateRequest {

    private String description;

    private Boolean active;

    @Min(value = 1, message = "Level must be at least 1")
    private Integer level;
}
