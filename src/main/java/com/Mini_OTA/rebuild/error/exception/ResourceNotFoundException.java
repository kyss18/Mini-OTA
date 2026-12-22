package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

import java.util.List;

/** 404 NOT_FOUND. */
public class ResourceNotFoundException extends AppException {
    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }

    public ResourceNotFoundException(List<String> errors) {
        super(HttpStatus.NOT_FOUND, errors);
    }

    protected ResourceNotFoundException(String message, String responseMessage) {
        super(HttpStatus.NOT_FOUND, message, responseMessage);
    }

    protected ResourceNotFoundException(List<String> errors, String responseMessage) {
        super(HttpStatus.NOT_FOUND, errors, responseMessage, false);
    }
}
