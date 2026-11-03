package com.Mini_OTA.rebuild.domain;

import java.util.List;

public class NotFound extends RuntimeException {
    private List<String> errors;
    public NotFound(List<String> errors) {
        super();
        this.errors = errors;
    }
    public NotFound(String error) {

        super(error);

        this.errors = List.of(error);

    }
    public List<String> getErrors() {

        return errors;

    }

}
