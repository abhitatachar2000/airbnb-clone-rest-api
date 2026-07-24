package com.clone.airbnb.exceptions.auth;

public class UserDeletedException extends RuntimeException {
    public UserDeletedException(String message) {
        super(message);
    }
    public UserDeletedException(String message, Throwable cause) {
        super(message, cause);
    }
}
