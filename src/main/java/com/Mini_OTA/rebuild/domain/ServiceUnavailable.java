package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.ServiceUnavailableException;

public class ServiceUnavailable extends ServiceUnavailableException {
    public ServiceUnavailable(String message) {
        super(message);
    }
}
