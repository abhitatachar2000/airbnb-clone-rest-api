package com.clone.airbnb.security.interfaces;

import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.entities.UserEntity;

public interface CredentialsMatchService {
    Boolean matchCredentials(String incomingPassword, String storedPassword);
}
