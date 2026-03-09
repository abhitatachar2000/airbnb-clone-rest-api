package com.clone.airbnb.security.interfaces;

import com.clone.airbnb.entities.UserEntity;

public interface JWTService {
    public String getAccessToken(UserEntity userEntity);
    public String getRefreshToken(UserEntity userEntity);
    public Long getUserIDFromJwtToken(String token);
}
