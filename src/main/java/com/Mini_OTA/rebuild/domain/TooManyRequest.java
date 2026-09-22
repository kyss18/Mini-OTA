package com.Mini_OTA.rebuild.domain;

public class TooManyRequest extends RuntimeException {
    public TooManyRequest(String message) {
        super(message);
    }
}
