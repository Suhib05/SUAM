package com.suam.exception;

/** The signed-in user is not allowed to perform this operation. Rendered as HTTP 403. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
