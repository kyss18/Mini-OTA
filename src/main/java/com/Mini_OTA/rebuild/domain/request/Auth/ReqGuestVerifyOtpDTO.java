package com.Mini_OTA.rebuild.domain.request.Auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReqGuestVerifyOtpDTO {
    @NotBlank(message = "Email is required")
    @Email(
            regexp = "[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,3}",
            message = "Email format incorrect"
    )
    private String email;
    @NotBlank(message = "Otp is required")
    @Pattern(regexp = "^[0-9]{6}$", message = "Otp incorrect")
    private String otp;
    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    private String fullName;
    @NotBlank(message = "Phone is required")
    @Pattern(
            regexp = "^\\+?[0-9]{8,15}$",
            message = "Phone must contain 8 to 15 digits with an optional leading +"
    )
    private String phone;
}
