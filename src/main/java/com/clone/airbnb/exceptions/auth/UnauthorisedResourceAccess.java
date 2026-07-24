package com.clone.airbnb.exceptions.auth;

public class UnauthorisedResourceAccess extends RuntimeException {
    public UnauthorisedResourceAccess(String message) {
        super(message);
    }
    public UnauthorisedResourceAccess(String message, Throwable cause) {
        super(message, cause);
    }
}
