package com.Mini_OTA.rebuild.domain.request.View;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReqUpdateViewDTO {
    @NotNull(message = "View id is required")
    private Long id;
    @NotBlank(message = "View name is required")
    private String name;
    @NotBlank(message = "View icon is required")
    private String icon;
}
