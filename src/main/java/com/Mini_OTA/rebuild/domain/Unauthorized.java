package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.UnauthorizedException;

public class Unauthorized extends UnauthorizedException {
    public static final String TOKEN_REVOKED = "TOKEN_REVOKED";

    public Unauthorized(String code, String message) {
        super(code, message);
    }
}
