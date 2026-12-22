package com.Mini_OTA.rebuild.error.exception;

import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.List;

/**
 * Base of every custom (unchecked) API exception. Global_exception renders all of them
 * with one handler: {@code statuscode = status}, {@code error = errors} (a single string
 * when there is one error, an array when there are several or {@link #isAlwaysArray()}),
 * {@code message = responseMessage}.
 * <p>
 * Being a RuntimeException, it needs no {@code throws} clause and makes Spring roll back
 * the surrounding {@code @Transactional} method.
 */
public abstract class AppException extends RuntimeException {
    public static final String DEFAULT_RESPONSE_MESSAGE = "Call API failed";

    private final HttpStatus status;
    private final List<String> errors;
    // Compatibility knobs so the legacy exceptions keep their exact JSON.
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
