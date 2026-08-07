package com.clone.airbnb.security;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import com.clone.airbnb.exceptions.auth.TokenParsingException;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

@ExtendWith(MockitoExtension.class)
public class JWTServiceImplTest {

    @InjectMocks
    private JWTServiceImpl jwtService;

    @Mock
    private UserEntity userEntity;

    @Test
    void generatesAccessTokenAsExpected() throws RuntimeException {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);

        ReflectionTestUtils.setField(jwtService, "jwtSecretKey", "6JJNN8VVG0t5kBjGpzVTAM4lSE2jznXWogStiDvEYrj" );

        String obtainedAccessToken = jwtService.getAccessToken(testUser);

        // assert token structure
        Assertions.assertNotNull(obtainedAccessToken);
        Assertions.assertEquals(3, obtainedAccessToken.split("\\.").length);

        Claims tokenClaims = decodeJwt(obtainedAccessToken);

        Date issuedAt = tokenClaims.getIssuedAt();
        Date expiration = tokenClaims.getExpiration();
        Long subject = Long.valueOf(tokenClaims.getSubject());
        String email = tokenClaims.get("email").toString();
        String updateVersion = tokenClaims.get("updateVersion").toString();
        String userVersion = tokenClaims.get("userVersion").toString();
        HashSet roles = (HashSet) tokenClaims.get("roles", List.class)
                .stream()
                .map(role -> Roles.valueOf((String) role))
                .collect(Collectors.toSet());

        Assertions.assertEquals(testUser.getId(), subject);
        Assertions.assertEquals(testUser.getUsername(), email);
        Assertions.assertEquals(testUser.getUpdateVersion().toString(), updateVersion);
        Assertions.assertEquals(testUser.getUserVersion().toString(), userVersion);
        Assertions.assertEquals(testUser.getRoles(), roles);
        Assertions.assertTrue(expiration.after(issuedAt));

        // <2000 because I am maintaining a buffer here and exact time check did not work
        long diffMillis = expiration.getTime() - issuedAt.getTime();
        long expectedMillis = 1000 * 60 * 10;
        Assertions.assertTrue(Math.abs(diffMillis - expectedMillis) < 2000);
    }

    @Test
    void generatesAccessTokenThrowsExceptionWhenInvalidSecret() throws RuntimeException {
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey", null);
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);
        Assertions.assertThrows(RuntimeException.class, () -> jwtService.getAccessToken(testUser));
    }

    @Test
    void generatesRefreshTokenAsExpected() throws RuntimeException {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);

        ReflectionTestUtils.setField(jwtService, "jwtSecretKey", "6JJNN8VVG0t5kBjGpzVTAM4lSE2jznXWogStiDvEYrj" );

        String obtainedRefreshToken = jwtService.getRefreshToken(testUser);
        Assertions.assertNotNull(obtainedRefreshToken);
        Assertions.assertEquals(3, obtainedRefreshToken.split("\\.").length);

        Claims tokenClaims = decodeJwt(obtainedRefreshToken);
        Long subject = Long.valueOf(tokenClaims.getSubject());
        String updateVersion = tokenClaims.get("updateVersion").toString();
        String userVersion = tokenClaims.get("userVersion").toString();

        Date issuedAt = tokenClaims.getIssuedAt();
        Date expiration = tokenClaims.getExpiration();

        Assertions.assertEquals(testUser.getId(), subject);
        Assertions.assertTrue(expiration.after(issuedAt));
        Assertions.assertEquals(testUser.getUpdateVersion().toString(), updateVersion);
        Assertions.assertEquals(testUser.getUserVersion().toString(), userVersion);


        long diffMillis = expiration.getTime() - issuedAt.getTime();
        long expectedMillis = 1000 * 60 * 60 * 24;

        Assertions.assertTrue(Math.abs(diffMillis - expectedMillis) < 2000);
    }

    @Test
    void generatesRefreshTokenThrowsExceptionWhenInvalidSecret() throws RuntimeException {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey", null);
        testUser.setId(1L);
        Assertions.assertThrows(RuntimeException.class, () -> jwtService.getRefreshToken(testUser));
    }

    @Test
    void returnsIdFromValidJwtToken() throws RuntimeException, TokenParsingException  {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                "6JJNN8VVG0t5kBjGpzVTAM4lSE2jznXWogStiDvEYrj" );
        String obtainedToken = jwtService.getAccessToken(testUser);
        Long obtainedID = jwtService.getUserIDFromJwtToken(obtainedToken);
        Assertions.assertEquals(testUser.getId(), obtainedID);
    }

    @Test
    void throwsExceptionIfObtainingIdFromTokenFails() throws RuntimeException, TokenParsingException {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                "6JJNN8VVG0t5kBjGpzVTAM4lSE2jznXWogStiDvEYrj" );
        String obtainedToken = jwtService.getAccessToken(testUser);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                null );
        Assertions.assertThrows(TokenParsingException.class, () -> jwtService.getUserIDFromJwtToken(obtainedToken));
    }

    @Test
    void returnsAuthoritiesFromValidJwtToken() throws RuntimeException, TokenParsingException {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                "6JJNN8VVG0t5kBjGpzVTAM4lSE2jznXWogStiDvEYrj" );

        String obtainedToken = jwtService.getAccessToken(testUser);
        Set<GrantedAuthority> obtainedAuthorities = jwtService.getAuthoritiesFromJwtToken(obtainedToken);

        Set<String> authorityNames = obtainedAuthorities.stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        Assertions.assertEquals(2, obtainedAuthorities.size());
        Assertions.assertTrue(authorityNames.contains(String.format("ROLE_%s", Roles.USER.name())));
        Assertions.assertTrue(authorityNames.contains(String.format("ROLE_%s", Roles.ADMIN.name())));
    }

    @Test
    void throwsExceptionIfObtainingAuthoritiesFromTokenFails() throws RuntimeException, TokenParsingException {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                "6JJNN8VVG0t5kBjGpzVTAM4lSE2jznXWogStiDvEYrj" );
        String obtainedToken = jwtService.getAccessToken(testUser);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                null );

        Assertions.assertThrows(TokenParsingException.class, () -> jwtService.getAuthoritiesFromJwtToken(obtainedToken));
    }

    @Test
    void returnsVersionsFromValidJwtToken() throws TokenParsingException {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                "6JJNN8VVG0t5kBjGpzVTAM4lSE2jznXWogStiDvEYrj" );

        String obtainedToken = jwtService.getAccessToken(testUser);
        Map<String, Integer> versions = jwtService.getVersions(obtainedToken);
        Assertions.assertEquals(versions.get("userVersion"), 1);
        Assertions.assertEquals(versions.get("updateVersion"), 1);
    }

    @Test
    void throwsExceptionIfObtainingVersionsFromTokenFails() throws RuntimeException, TokenParsingException {
        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(1L);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                "6JJNN8VVG0t5kBjGpzVTAM4lSE2jznXWogStiDvEYrj" );
        String obtainedToken = jwtService.getAccessToken(testUser);
        ReflectionTestUtils.setField(jwtService, "jwtSecretKey",
                null );

        Assertions.assertThrows(TokenParsingException.class, () -> jwtService.getVersions(obtainedToken));
    }

    private Claims decodeJwt(String token) {
        Claims claims = Jwts.parser()
                            .verifyWith(jwtService.getSigningKey())
                            .build()
                            .parseSignedClaims(token)
                            .getPayload();

        return claims;

    }

    private static @NonNull UserEntity getUserEntity(String mail, String password) {
        return new UserEntity(
                "John",
                "Doe",
                LocalDate.of(2022, 01, 02),
                Gender.M,
                mail,
                password,
                Instant.now().toString(),
                new HashSet<>(Set.of(Roles.USER, Roles.ADMIN))
        );
    }
}
