package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.UnauthorizedException;

// 401 with a machine-readable error code, e.g. TOKEN_REVOKED from POST /api/v1/auth/refresh.
// Global_exception renders it as {"statuscode":401,"error":<code>,"message":<message>,"data":null}.
// Legacy name kept for compatibility.
public class Unauthorized extends UnauthorizedException {
    public static final String TOKEN_REVOKED = "TOKEN_REVOKED";

    public Unauthorized(String code, String message) {
        super(code, message);
    }
}
