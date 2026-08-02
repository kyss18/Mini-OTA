package com.Mini_OTA.rebuild.domain.request.Auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GoogleToken {
    @NotBlank(message = "Credential is required")
    private String credential;
}
