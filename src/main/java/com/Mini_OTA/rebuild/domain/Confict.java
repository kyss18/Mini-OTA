package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.ConflictException;

import java.util.List;

// Legacy name kept for compatibility (409 CONFLICT, message "Call API success").
public class Confict extends ConflictException {
    public Confict(List<String> errors) {
        super(errors, "Call API success");
    }

    public Confict(String error) {
        super(error, "Call API success");
    }
}
