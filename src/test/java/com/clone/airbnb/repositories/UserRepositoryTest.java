package com.clone.airbnb.repositories;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.utils.AbstractPostgresContainerTest;

@ActiveProfiles("test")
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(LiquibaseAutoConfiguration.class)
public class UserRepositoryTest extends AbstractPostgresContainerTest {
    @Autowired
    public UserRepository userRepository;

    @Test
    void shouldSaveNewValidUser() {
        assertThat(userRepository.findAll()).isEmpty();
        UserEntity newUser = getUserEntity("jhon.doe@example.com", "testPassword@123");
        userRepository.save(newUser);

        assertThat(userRepository.findAll()).hasSize(1);
        Assertions.assertEquals("jhon.doe@example.com", userRepository.findAll().getFirst().getUsername());
    }

    @Test
    void shouldInsertNewValidUserUsingCustomRepositoryInsert() {
        assertThat(userRepository.findAll()).isEmpty();
        UserEntity newUser = getUserEntity("janet.doe@example.com", "insertPassword@123");
        userRepository.insert(newUser);

        assertThat(userRepository.findAll()).hasSize(1);
        Assertions.assertEquals("janet.doe@example.com", userRepository.findAll().getFirst().getUsername());
    }

    @Test
    void shouldNotSaveUserWithInvalidFieldValues() {
        assertThat(userRepository.findAll().isEmpty());
        UserEntity newUser = getUserEntity(null, null);
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> userRepository.save(newUser));
    }

    @Test
    void shouldNotSaveUserWithInvalidEmailAddress() {
        assertThat(userRepository.findAll().isEmpty());
        UserEntity newUser = getUserEntity("invalidEmailAddress", "testPassword@123");
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> userRepository.save(newUser));
    }

    @Test
    void shouldNotSaveUserWithInvaidPassword() {
        assertThat(userRepository.findAll().isEmpty());
        UserEntity newUser = getUserEntity("jhon.doe@example.com", "test@123");
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> userRepository.save(newUser));
    }

    @Test
    void findsExistingUserById() {
        UserEntity newUser = getUserEntity("jhon.doe@example.com", "testPassword@123");
        UserEntity savedUser = userRepository.save(newUser);
        UserEntity foundUser = userRepository.findById(savedUser.getId()).orElse(null);
        Assertions.assertNotNull(foundUser);
        Assertions.assertEquals("jhon.doe@example.com", foundUser.getUsername());
    }

    @Test
    void returnsNoUserIfMatchingUserDoesNotExist() {
        UserEntity newUser = getUserEntity("jhon.doe@example.com", "testPassword@123");
        userRepository.save(newUser);
        UserEntity foundUser = userRepository.findById(9999L).orElse(null);
        Assertions.assertNull(foundUser);
    }

    @Test
    void findsUserByEmail() {
        UserEntity newUser = getUserEntity("jhon.doe@example.com", "testPassword@123");
        userRepository.save(newUser);
        UserEntity foundUser = userRepository.findByEmail("jhon.doe@example.com").orElse(null);
        Assertions.assertNotNull(foundUser);
        Assertions.assertEquals("jhon.doe@example.com", foundUser.getUsername());
    }

    @Test
    void findsNoUserWhenNoUserWithMatchingEmailExists() {
        UserEntity newUser = getUserEntity("jhon.doe@example.com", "testPassword@123");
        userRepository.save(newUser);
        UserEntity foundUser = userRepository.findByEmail("testUser@example.com").orElse(null);
        Assertions.assertNull(foundUser);
    }

    @Test
    void deletesExistingUser() {
        UserEntity newUser = getUserEntity("jhon.doe@example.com", "testPassword@123");
        userRepository.save(newUser);
        UserEntity foundUser = userRepository.findByEmail("jhon.doe@example.com").orElse(null);
        Assertions.assertNotNull(foundUser); // user exists
        userRepository.deleteById(foundUser.getId()); // delete the found user
        UserEntity foundUserAfterDeletion = userRepository.findByEmail("jhon.doe@example.com").orElse(null);
        Assertions.assertNull(foundUserAfterDeletion);
    }

    @Test
    void updatesExistingUser() {
        UserEntity newUser = getUserEntity("jhon.doe@example.com", "testPassword@123");
        UserEntity savedUser = userRepository.save(newUser);
        Assertions.assertEquals("testPassword@123", savedUser.getPassword());

        UserEntity updatedUser = getUserEntity("jhon.doe@example.com", "testPassword@456");
        updatedUser.setId(savedUser.getId());
        UserEntity result = userRepository.save(updatedUser);

        Assertions.assertEquals("testPassword@456", result.getPassword());
        Assertions.assertEquals(savedUser.getId(), result.getId());
    }

    // Handling of deletion and updation of non-existing users should be handled at the application layer based on weather or not matching user exists.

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
