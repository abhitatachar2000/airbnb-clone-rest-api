package com.clone.airbnb.security;

import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.security.interfaces.CredentialsMatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CredentialsMatchServiceImpl implements CredentialsMatchService {

    private final PasswordEncoder passwordEncoder;

    @Override
    public Boolean matchCredentials(String incomingPassword, String storedPassword) {
        return passwordEncoder.matches(incomingPassword, storedPassword);
    }
}
