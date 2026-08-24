package com.Mini_OTA.rebuild.domain;

import java.util.List;

public class Confict extends RuntimeException {
    private List<String> errors;
    public Confict(List<String> errors) {
        super();
        this.errors = errors;
    }
    public Confict(String error) {

        super(error);

        this.errors = List.of(error);

    }
    public List<String> getErrors() {

        return errors;

    }
}
