package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.UnprocessableEntityException;

public class UnprocessableEntity extends UnprocessableEntityException {
    public UnprocessableEntity(String message) {
        super(message);
    }
}
