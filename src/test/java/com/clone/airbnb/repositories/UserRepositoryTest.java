package com.clone.airbnb.repositories;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@DataJpaTest
public class UserRepositoryTest {
    @Autowired
    public UserRepository userRepository;

    @Test
    void shouldSaveNewValidUser() {
        assertThat(userRepository.findAll().isEmpty());
        UserEntity newUser = new UserEntity(
                "John",
                "Doe",
                LocalDate.of(2022, 01, 02),
                Gender.M,
                "jhon.doe@example.com",
                "testPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER, Roles.ADMIN)
        );
        userRepository.save(newUser);
        Assertions.assertEquals(1, userRepository.findAll().toArray().length);
        Assertions.assertEquals("jhon.doe@example.com", userRepository.findAll().getFirst().getUsername());
    }

    @Test
    void shouldNotSaveInvalidUser() {
        assertThat(userRepository.findAll().isEmpty());
        UserEntity newUser = new UserEntity(
                "John",
                "Doe",
                LocalDate.of(2022, 01, 02),
                Gender.M,
                null,
                "testPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER, Roles.ADMIN)
        );
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> userRepository.save(newUser));
    }

    @Test
    void findsExistingUserById() {
        UserEntity newUser = new UserEntity(
                "John",
                "Doe",
                LocalDate.of(2022, 01, 02),
                Gender.M,
                "jhon.doe@example.com",
                "testPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER, Roles.ADMIN)
        );

        UserEntity savedUser = userRepository.save(newUser);
        //first user always has ID 1L
        UserEntity foundUser = userRepository.findById(savedUser.getId()).orElse(null);
        Assertions.assertNotNull(foundUser);
        Assertions.assertEquals("jhon.doe@example.com", foundUser.getUsername());
    }

    @Test
    void returnsNoUserIfMatchingUserDoesNotExist() {
        UserEntity newUser = new UserEntity(
                "John",
                "Doe",
                LocalDate.of(2022, 01, 02),
                Gender.M,
                "jhon.doe@example.com",
                "testPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER, Roles.ADMIN)
        );

        userRepository.save(newUser);
        UserEntity foundUser = userRepository.findById(2L).orElse(null);
        Assertions.assertNull(foundUser);
    }

    @Test
    void findsUserByEmail() {
        UserEntity newUser = new UserEntity(
                "John",
                "Doe",
                LocalDate.of(2022, 01, 02),
                Gender.M,
                "jhon.doe@example.com",
                "testPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER, Roles.ADMIN)
        );

        userRepository.save(newUser);
        UserEntity foundUser = userRepository.findByEmail("jhon.doe@example.com").orElse(null);
        Assertions.assertNotNull(foundUser);
        Assertions.assertEquals("jhon.doe@example.com", foundUser.getUsername());
    }

    @Test
    void findsNoUserWhenNoUserWithMatchingEmailExists() {
        UserEntity newUser = new UserEntity(
                "John",
                "Doe",
                LocalDate.of(2022, 01, 02),
                Gender.M,
                "jhon.doe@example.com",
                "testPassword@123",
                Instant.now().toString(),
                Set.of(Roles.USER, Roles.ADMIN)
        );

        userRepository.save(newUser);
        UserEntity foundUser = userRepository.findByEmail("testUser@example.com").orElse(null);
        Assertions.assertNull(foundUser);
    }


}
