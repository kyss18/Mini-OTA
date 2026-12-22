package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.TooManyRequestException;

// Legacy name kept for compatibility (429 TOO_MANY_REQUESTS, data = {"retryAfter": n}).
public class TooManyRequest extends TooManyRequestException {
    public TooManyRequest(String message) {
        this(message, 0);
    }

    public TooManyRequest(String message, long retryAfter) {
        super(message, retryAfter);
    }
}
