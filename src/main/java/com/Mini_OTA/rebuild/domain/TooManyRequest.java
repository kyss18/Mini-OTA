package com.Mini_OTA.rebuild.domain;

public class TooManyRequest extends RuntimeException {
    private final long retryAfter;

    public TooManyRequest(String message) {
        this(message, 0);
    }

    public TooManyRequest(String message, long retryAfter) {
        super(message);
        this.retryAfter = retryAfter;
    }

    public long getRetryAfter() {
        return retryAfter;
    }
}
