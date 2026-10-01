package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// Admin-forced change: sessionId comes from /users/me/password-change-session; no old password.
@Getter
@Setter
public class ReqForcedPasswordChangeDTO {
    @NotBlank(message = "Session id is required")
    private String sessionId;
    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "New password must be at least 8 characters")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "New password must contain at least one letter and one digit")
    private String newPassword;
}
