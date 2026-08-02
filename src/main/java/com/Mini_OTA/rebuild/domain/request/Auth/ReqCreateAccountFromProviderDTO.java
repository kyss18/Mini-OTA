package com.Mini_OTA.rebuild.domain.request.Auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.Setter;

@Data
public class ReqCreateAccountFromProviderDTO {
    @NotBlank(message = "Username is required")
    private String username;
    @NotBlank(message = "Phone is required")
    private String phone;
    @NotBlank(message = "Session id is required")
    private String sessionId;
}
