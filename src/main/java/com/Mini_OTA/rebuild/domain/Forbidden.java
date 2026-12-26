package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.ForbiddenException;

public class Forbidden extends ForbiddenException {
    public Forbidden(String message) {
        super(message);
    }
}
