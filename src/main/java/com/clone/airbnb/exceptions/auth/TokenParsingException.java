package com.clone.airbnb.exceptions.auth;

public class TokenParsingException extends Exception {
    public TokenParsingException(String message) {
        super(message);
    }

    public TokenParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
