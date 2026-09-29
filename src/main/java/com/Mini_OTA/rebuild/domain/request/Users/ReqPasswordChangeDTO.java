package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReqPasswordChangeDTO {
    @NotBlank(message = "Token is required")
    private String token;
    @NotBlank(message = "New password is required")
    private String newPassword;
}
