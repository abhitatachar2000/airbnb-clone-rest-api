package com.clone.airbnb.exceptions.users;

public class PasswordUnchangedException extends RuntimeException {
    public PasswordUnchangedException(String message) {
        super(message);
    }

    public PasswordUnchangedException(String message, Throwable cause) {
        super(message, cause);
    }
}
