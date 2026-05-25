package com.clone.airbnb.exceptions.auth;

public class UnauthorisedLoginException extends RuntimeException {
    public UnauthorisedLoginException(String message) {
        super(message);
    }
    public UnauthorisedLoginException(String message, Throwable cause) {
        super(message, cause);
    }
}
