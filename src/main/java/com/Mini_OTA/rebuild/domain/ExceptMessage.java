package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.BadRequestException;

// Legacy name kept for compatibility; now unchecked (400 BAD_REQUEST).
public class ExceptMessage extends BadRequestException {
    public ExceptMessage(String message) {
        super(message);
    }
}
