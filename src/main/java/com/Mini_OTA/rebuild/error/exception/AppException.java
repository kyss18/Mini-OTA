package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.List;

public abstract class AppException extends RuntimeException {
    public static final String DEFAULT_RESPONSE_MESSAGE = "Call API failed";

    private final HttpStatus status;
    private final List<String> errors;
    private final String responseMessage;
    private final boolean alwaysArray;

    protected AppException(HttpStatus status, String message) {
        this(status, message, DEFAULT_RESPONSE_MESSAGE);
    }

    protected AppException(HttpStatus status, List<String> errors) {
        this(status, errors, DEFAULT_RESPONSE_MESSAGE, false);
    }

    protected AppException(HttpStatus status, String message, String responseMessage) {
        super(message);
        this.status = status;
        this.errors = Collections.singletonList(message);
        this.responseMessage = responseMessage;
        this.alwaysArray = false;
    }

    protected AppException(HttpStatus status, List<String> errors, String responseMessage, boolean alwaysArray) {
        super(errors == null ? null : String.join(", ", errors));
        this.status = status;
        this.errors = errors;
        this.responseMessage = responseMessage;
        this.alwaysArray = alwaysArray;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public List<String> getErrors() {
        return errors;
    }

    public String getResponseMessage() {
        return responseMessage;
    }

    public boolean isAlwaysArray() {
        return alwaysArray;
    }
}
