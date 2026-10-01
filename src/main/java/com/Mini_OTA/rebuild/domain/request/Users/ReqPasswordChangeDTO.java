package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReqPasswordChangeDTO {
    @NotBlank(message = "Token is required")
    private String token;
    // Required only when the link came from a change request and the user already has a password.
    private String oldPassword;
    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "New password must be at least 8 characters")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "New password must contain at least one letter and one digit")
    private String newPassword;
}
