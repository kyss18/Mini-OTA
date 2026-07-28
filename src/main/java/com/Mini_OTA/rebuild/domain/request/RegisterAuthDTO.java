package com.Mini_OTA.rebuild.domain.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterAuthDTO {
    @NotBlank(message = "Phone is required")
    private String phoneNumber;
}
