package com.clone.airbnb.security.interfaces;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Roles;
import org.springframework.security.core.GrantedAuthority;

import java.util.Date;
import java.util.Set;

public interface JWTService {
    public String getAccessToken(UserEntity userEntity);
    public String getRefreshToken(UserEntity userEntity);
    public Long getUserIDFromJwtToken(String token);
    public Set<GrantedAuthority> getAuthoritiesFromJwtToken(String token);
    public Date getTokenExpiry(String Token);
}
