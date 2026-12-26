package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.GoneException;

public class Gone extends GoneException {
    public Gone(String message) {
        super(message);
    }
}
