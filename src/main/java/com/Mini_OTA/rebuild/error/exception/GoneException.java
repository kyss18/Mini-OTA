package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

/** 410 GONE. */
public class GoneException extends AppException {
    public GoneException(String message) {
        super(HttpStatus.GONE, message);
    }
}
