package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.TooManyRequestException;

public class TooManyRequest extends TooManyRequestException {
    public TooManyRequest(String message) {
        this(message, 0);
    }

    public TooManyRequest(String message, long retryAfter) {
        super(message, retryAfter);
    }
}
