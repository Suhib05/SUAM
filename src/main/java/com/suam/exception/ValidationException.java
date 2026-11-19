package com.suam.exception;

/** A user-correctable problem with submitted input. The message is safe to display. */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
