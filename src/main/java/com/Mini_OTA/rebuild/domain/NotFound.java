package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.ResourceNotFoundException;

import java.util.List;

// Legacy name kept for compatibility (404 NOT_FOUND).
public class NotFound extends ResourceNotFoundException {
    public NotFound(List<String> errors) {
        super(errors);
    }

    public NotFound(String error) {
        super(error);
    }
}
