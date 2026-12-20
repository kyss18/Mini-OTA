package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

// Body for the dev-only POST /api/v1/dev/users/owner. No hotelId / role:
// the account is always ROLE_OWNER with no hotel (set up later via POST /hotels).
@Getter
@Setter
public class ReqCreateOwnerDTO {
    @NotBlank(message = "Full Name is required")
    private String fullName;
    @NotBlank(message = "Username is required")
    private String username;
    @NotBlank(message = "Email is required")
    @Email(regexp = "[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,3}", message = "Email incorrect")
    private String email;
    @NotBlank(message = "Password is required")
    private String password;
    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Phone number is invalid")
    private String phone;
}
