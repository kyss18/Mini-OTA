package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

/**
 * 401 UNAUTHORIZED with a machine-readable code. Rendered as
 * {@code {"statuscode":401,"error":<code>,"message":<message>,"data":null}}.
 */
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
