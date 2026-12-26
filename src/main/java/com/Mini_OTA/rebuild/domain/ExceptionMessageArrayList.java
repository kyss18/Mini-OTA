package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.error.exception.BadRequestException;

import java.util.List;

public class ExceptionMessageArrayList extends BadRequestException {
    public ExceptionMessageArrayList(List<String> errors) {
        this(errors, false);
    }

    public ExceptionMessageArrayList(List<String> errors, boolean alwaysArray) {
        super(errors, "Call API success", alwaysArray);
    }
}
