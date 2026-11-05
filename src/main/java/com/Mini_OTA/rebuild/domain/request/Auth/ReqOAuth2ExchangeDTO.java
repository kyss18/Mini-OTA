package com.Mini_OTA.rebuild.domain.request.Auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

// Đổi "code" 1 lần nhận được ở query ?code=... sau khi Spring Security
// redirect về FE (xem OAuth2SuccessHandler + /api/account/oauth/callback bên
// FE) lấy access_token thật — POST /auth/oauth2/exchange.
@Getter
@Setter
public class ReqOAuth2ExchangeDTO {
    @NotBlank(message = "Code is required")
    private String code;
}
