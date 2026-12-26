package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.BadRequestException;

public class ExceptMessage extends BadRequestException {
    public ExceptMessage(String message) {
        super(message);
    }
}
