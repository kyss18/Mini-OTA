package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class ReqUpdateMeLocal {

    private String fullName;
    private String username;
    private String email;
    private String phone;
    @NotBlank(message = "Password is required")
    private String password;

}
