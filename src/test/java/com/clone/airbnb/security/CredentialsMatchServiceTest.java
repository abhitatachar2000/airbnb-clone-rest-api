package com.clone.airbnb.security;

import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.mockito.ArgumentMatchers.any;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CredentialsMatchServiceTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CredentialsMatchServiceImpl credentialsMatchService;

    @Test
    void returnsTrueWhenCredentialsMatch() {
        UserEntity userEntity = new UserEntity(
                "firstName",
                "lastName",
                LocalDate.now(),
                Gender.M,
                "test@example.com",
                "test-encoded-password",
                Instant.now().toString(),
                Set.of(Roles.USER, Roles.ADMIN)
        );

        UpdateUsernameDTO usernameDTO = new UpdateUsernameDTO();
        usernameDTO.setCurrentEmailAddress("test@example.com");
        usernameDTO.setNewEmailAddress("testNew@example.com");
        usernameDTO.setPassword("TestPassword@123");

        when(passwordEncoder.matches(any(String.class), any(String.class))).thenReturn(true);
        Boolean matches = credentialsMatchService.matchCredentials(userEntity.getPassword(), usernameDTO.getPassword());

        Assertions.assertTrue(matches);
    }

    @Test
    void returnsFalseWhenCredentialsDontMatch() {
        UserEntity userEntity = new UserEntity(
                "firstName",
                "lastName",
                LocalDate.now(),
                Gender.M,
                "test@example.com",
                "test-encoded-password",
                Instant.now().toString(),
                Set.of(Roles.USER, Roles.ADMIN)
        );

        UpdateUsernameDTO usernameDTO = new UpdateUsernameDTO();
        usernameDTO.setCurrentEmailAddress("testSomethingElse@example.com");
        usernameDTO.setNewEmailAddress("testNew@example.com");
        usernameDTO.setPassword("TestPassword@123");

        when(passwordEncoder.matches(any(String.class), any(String.class))).thenReturn(false);
        Boolean matches = credentialsMatchService.matchCredentials(userEntity.getPassword(), usernameDTO.getPassword());

        Assertions.assertFalse(matches);
    }
}
