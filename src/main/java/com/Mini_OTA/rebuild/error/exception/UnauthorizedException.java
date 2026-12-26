package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends AppException {
    private final String code;

    public UnauthorizedException(String code, String message) {
        super(HttpStatus.UNAUTHORIZED, message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
