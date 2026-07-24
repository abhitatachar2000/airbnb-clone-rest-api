package com.clone.airbnb.security.interfaces;

import java.util.Date;
import java.util.Map;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.auth.TokenParsingException;

public interface JWTService {
    public String getAccessToken(UserEntity userEntity) throws RuntimeException;
    public String getRefreshToken(UserEntity userEntity) throws RuntimeException;
    public Long getUserIDFromJwtToken(String token) throws TokenParsingException;
    public Set<GrantedAuthority> getAuthoritiesFromJwtToken(String token) throws TokenParsingException;
    public Date getTokenExpiry(String token) throws TokenParsingException;
    public Map<String, Integer> getVersions(String token) throws TokenParsingException;
}
