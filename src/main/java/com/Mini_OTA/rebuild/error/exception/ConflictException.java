package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

import java.util.List;

/** 409 CONFLICT. */
public class ConflictException extends AppException {
    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }

    public ConflictException(List<String> errors) {
        super(HttpStatus.CONFLICT, errors);
    }

    protected ConflictException(String message, String responseMessage) {
        super(HttpStatus.CONFLICT, message, responseMessage);
    }

    protected ConflictException(List<String> errors, String responseMessage) {
        super(HttpStatus.CONFLICT, errors, responseMessage, false);
    }
}
