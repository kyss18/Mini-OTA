package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

import java.util.List;

/** 400 BAD_REQUEST. */
public class BadRequestException extends AppException {
    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public BadRequestException(List<String> errors) {
        super(HttpStatus.BAD_REQUEST, errors);
    }

    protected BadRequestException(List<String> errors, String responseMessage, boolean alwaysArray) {
        super(HttpStatus.BAD_REQUEST, errors, responseMessage, alwaysArray);
    }
}
