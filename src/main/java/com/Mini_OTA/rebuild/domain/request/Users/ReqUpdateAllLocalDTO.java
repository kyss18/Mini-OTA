package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class ReqUpdateAllLocalDTO {
    @NotNull(message = "Id is required")
    private Long id;
    private String fullName;
    private String username;
    private String email;
    private String phone;
}
