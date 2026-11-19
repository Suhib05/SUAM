package com.suam.exception;

/** Wraps a JDBC failure. The message is for logs only and never shown to users. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
