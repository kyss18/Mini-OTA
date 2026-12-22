package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

/** 429 TOO_MANY_REQUESTS; rendered with {@code data = {"retryAfter": n}}. */
public class TooManyRequestException extends AppException {
    private final long retryAfter;

    public TooManyRequestException(String message, long retryAfter) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
        this.retryAfter = retryAfter;
    }

    public long getRetryAfter() {
        return retryAfter;
    }
}
