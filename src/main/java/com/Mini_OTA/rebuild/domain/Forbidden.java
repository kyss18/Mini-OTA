package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.ForbiddenException;

// Legacy name kept for compatibility (403 FORBIDDEN).
public class Forbidden extends ForbiddenException {
    public Forbidden(String message) {
        super(message);
    }
}
