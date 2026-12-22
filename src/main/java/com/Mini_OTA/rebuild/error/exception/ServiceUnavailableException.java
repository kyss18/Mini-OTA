package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

/** 503 SERVICE_UNAVAILABLE. */
public class ServiceUnavailableException extends AppException {
    public ServiceUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
