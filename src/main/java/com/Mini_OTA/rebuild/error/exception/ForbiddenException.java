package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

/** 403 FORBIDDEN. */
public class ForbiddenException extends AppException {
    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
