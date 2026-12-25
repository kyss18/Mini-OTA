package com.Mini_OTA.rebuild.domain.request.Auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReqOAuth2ExchangeDTO {
    @NotBlank(message = "Code is required")
    private String code;
}
