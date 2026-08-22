package com.Mini_OTA.rebuild.domain;

public class Forbidden extends RuntimeException  {
    public Forbidden(String message) {
        super(message);
    }
}
