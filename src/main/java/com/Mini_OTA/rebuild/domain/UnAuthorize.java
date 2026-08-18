package com.Mini_OTA.rebuild.domain;

public class UnAuthorize extends RuntimeException  {
    public UnAuthorize(String message) {
        super(message);
    }
}
