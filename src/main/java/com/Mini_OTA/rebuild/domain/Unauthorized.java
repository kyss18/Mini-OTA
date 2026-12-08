package com.Mini_OTA.rebuild.domain;

// 401 with a machine-readable error code, e.g. TOKEN_REVOKED from POST /api/v1/auth/refresh.
// Global_exception renders it as {"statuscode":401,"error":<code>,"message":<message>,"data":null}.
public class Unauthorized extends RuntimeException {
    public static final String TOKEN_REVOKED = "TOKEN_REVOKED";

    private final String code;

    public Unauthorized(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
