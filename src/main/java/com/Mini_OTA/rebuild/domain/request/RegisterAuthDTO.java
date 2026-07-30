package com.Mini_OTA.rebuild.domain.request;

import com.Mini_OTA.rebuild.domain.response.Auth.ResLoginAuth;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterAuthDTO {
    @NotBlank(message = "UserName is required")
    private String username;
    @NotBlank(message = "Phone is required")
    private String phoneNumber;
    @NotBlank(message = "Auth is required")
    private ResLoginAuth resLoginAuth;
}
