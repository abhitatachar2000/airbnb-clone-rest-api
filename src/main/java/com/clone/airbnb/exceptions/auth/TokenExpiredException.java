package com.clone.airbnb.exceptions.auth;

public class TokenExpiredException extends Exception{
    public TokenExpiredException(String messgae) {super(messgae);}
    public TokenExpiredException(String message, Throwable cause) {super(message, cause);}
}
