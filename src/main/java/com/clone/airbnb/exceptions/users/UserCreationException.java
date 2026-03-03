package com.clone.airbnb.exceptions.users;

public class UserCreationException extends RuntimeException {
    public UserCreationException(String message) {
        super(message);
    }

    public UserCreationException(String messgae, Throwable cause) {
        super(messgae, cause);
    }
}
