package com.clone.airbnb.security;

import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordManager {

    private final PasswordEncoder passwordEncoder;

    public PasswordManager() {
        this.passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    public String encodePassword(String plainTextPassword) {
        return passwordEncoder.encode(plainTextPassword);
    }

    public boolean isMatchingPassword(String incomingPassword, String storedEncodedPassword) {
        return passwordEncoder.matches(incomingPassword, storedEncodedPassword);
    }
}
