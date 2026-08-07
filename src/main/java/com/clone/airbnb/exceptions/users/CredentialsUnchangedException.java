package com.clone.airbnb.exceptions.users;

public class CredentialsUnchangedException extends RuntimeException {
    public CredentialsUnchangedException(String message) {
        super(message);
    }

    public CredentialsUnchangedException(String message, Throwable cause) {
        super(message, cause);
    }
}
