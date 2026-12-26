package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;

import java.util.List;

public class NotFound extends ResourceNotFoundException {
    public NotFound(List<String> errors) {
        super(errors);
    }

    public NotFound(String error) {
        super(error);
    }
}
