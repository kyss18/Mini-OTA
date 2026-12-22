package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

/** 422 UNPROCESSABLE_ENTITY. */
public class UnprocessableEntityException extends AppException {
    public UnprocessableEntityException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
