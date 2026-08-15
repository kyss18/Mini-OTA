package com.Mini_OTA.rebuild.domain.request.View;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReqCreateViewDTO {
    @NotBlank(message = "View name is required")
    private String name;
    @NotBlank(message = "View icon is required")
    private String icon;
}
