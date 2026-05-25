package com.clone.airbnb.exceptions.auth;

public class TokenRefreshClientException extends RuntimeException {
    public TokenRefreshClientException(String message) {
        super(message);
    }
    public TokenRefreshClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
