package com.clone.airbnb.security;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

import javax.crypto.SecretKey;

import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.exceptions.auth.TokenParsingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.security.interfaces.JWTService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JWTServiceImpl implements JWTService {

    @Value("${security.jwtSecretKey}")
    private String jwtSecretKey;

    private final Logger logger = LoggerFactory.getLogger(getClass());

    public SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecretKey.getBytes(StandardCharsets.UTF_8));
    }

    private final ObjectMapper om = new ObjectMapper();
    private final String TOKEN_GENERATION_FAIlURE = "Generating %s failed. Internal server error occurred.";
    private final String TOKEN_PARSING_EXCEPTION = "Parsing %s failed. Could not find %s";

    @Override
    public String getAccessToken(UserEntity userEntity) throws RuntimeException {
        try {
            return Jwts.builder()
                    .subject(userEntity.getId().toString())
                    .claim("email", userEntity.getUsername())
                    .claim("roles", userEntity.getRoles())
                    .claim("updateVersion", userEntity.getUpdateVersion())
                    .claim("userVersion", userEntity.getUserVersion())
                    .issuedAt(new Date())
                    .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 10)) // access token expires in 10 mins
                    .signWith(getSigningKey())
                    .compact();
        } catch (Exception e) {
            logger.error("Generating access token failed. The following exception occurred {}", e.getMessage(), e);
            throw new RuntimeException(String.format(TOKEN_GENERATION_FAIlURE, "access token"), e);
        }
    }

    @Override
    public String getRefreshToken(UserEntity userEntity) throws RuntimeException {
        try {
            return Jwts.builder()
                    .subject(userEntity.getId().toString())
                    .claim("updateVersion", userEntity.getUpdateVersion())
                    .claim("userVersion", userEntity.getUserVersion())
                    .issuedAt(new Date())
                    .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60 * 24)) // the refresh token expires in 24 hours
                    .signWith(getSigningKey())
                    .compact();
        } catch (Exception e) {
            logger.error("Generating refresh token failed. The following exception occurred {}", e.getMessage());
            throw new RuntimeException(String.format(TOKEN_GENERATION_FAIlURE, "refresh token"), e);
        }
    }

    @Override
    public Long getUserIDFromJwtToken(String token) throws TokenParsingException {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return Long.valueOf(claims.getSubject());
        } catch (Exception e) {
            logger.error("Finding user id from token failed. The following exception occurred: {}", e.getMessage());
            throw new TokenParsingException(String.format(TOKEN_PARSING_EXCEPTION, "access token", "id"), e);
        }
    }

    @Override
    public Set<GrantedAuthority> getAuthoritiesFromJwtToken(String token) throws TokenParsingException {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            List<?> rawRoles = (List<?>) claims.get("roles");
            Set<Roles> roles = rawRoles.stream()
                    .map(r -> om.convertValue(r, Roles.class))
                    .collect(Collectors.toSet());

            return roles.stream()
                    .map(role -> new SimpleGrantedAuthority(String.format("ROLE_%s", role.name())))
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            logger.error("Finding user roles from token failed. The following exception occurred: {}", e.getMessage());
            throw new TokenParsingException(String.format(TOKEN_PARSING_EXCEPTION, "access token", "roles"), e);
        }
    }

    @Override
    public Date getTokenExpiry(String token) throws TokenParsingException {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return claims.getExpiration();
        } catch (Exception e) {
            logger.error("Error fetching exception for token. The following error: {}", e.getMessage(), e);
            throw new TokenParsingException(String.format(TOKEN_PARSING_EXCEPTION, "token", "expiration"), e);
        }
    }

    @Override
    public Map<String, Integer> getVersions(String token) throws TokenParsingException {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Map<String, Integer> versionsMap = new HashMap<String, Integer>();
            versionsMap.put("userVersion", Integer.parseInt(claims.get("userVersion").toString()));
            versionsMap.put("updateVersion", Integer.parseInt(claims.get("updateVersion").toString()));
            return versionsMap;
        } catch (Exception ex) {
            logger.error("Error fetching exception for token. The following error: {}", ex.getMessage(), ex);
            throw new TokenParsingException(String.format(TOKEN_PARSING_EXCEPTION, "token", "versions"));
        }
    }
}
