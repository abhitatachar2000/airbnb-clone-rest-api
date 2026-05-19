package com.clone.airbnb.services;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.exceptions.users.UserDeletionException;
import com.clone.airbnb.exceptions.users.UserFetchException;
import com.clone.airbnb.exceptions.users.UserUpdateException;
import com.clone.airbnb.repositories.UserRepository;


@ExtendWith(MockitoExtension.class)
public class UsersServiceImplTest {
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UsersServiceImpl usersServiceImpl;

    @Test
    public void newUserIsCreatedSuccessfully(){
        UserEntity newUser = getUserEntity("john.doe@example.com", "TestPassword@123");
        newUser.setId(1L);
        when(userRepository.insert(any(UserEntity.class))).thenReturn(newUser);

        UserEntity savedUser = usersServiceImpl.addNewUser(newUser);

        Assertions.assertNotNull(savedUser);
        Assertions.assertEquals(newUser.getId(), savedUser.getId());
        verify(userRepository).insert(any(UserEntity.class));
    }

    @Test
    public void throwsEntityExistsExceptionWhenInsertingDuplicateUser() {
        UserEntity duplicateUser = getUserEntity("john.doe@example.com", "TestPassword@123");
        when(userRepository.insert(any(UserEntity.class))).thenThrow(new jakarta.persistence.EntityExistsException());

        Assertions.assertThrows(jakarta.persistence.EntityExistsException.class, () -> usersServiceImpl.addNewUser(duplicateUser));
    }

    @Test
    public void throwsUserCreationExceptionWhenUserCreationFails() {
        UserEntity invalidUser = getUserEntity("invalidUserEmail", "TestPassword@123");
        when(userRepository.insert(any(UserEntity.class))).thenThrow(DataIntegrityViolationException.class);

        Assertions.assertThrows(UserCreationException.class, () -> usersServiceImpl.addNewUser(invalidUser));
    }

    @Test
    public void returnsUserWhenUserWithIdExists() {
        Long testUserId = 1L;

        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(testUserId);
        when(userRepository.findById(any(Long.class))).thenReturn(Optional.of( testUser));

        UserEntity foundUser = usersServiceImpl.findUserById(testUserId).orElse(null);
        Assertions.assertNotNull(foundUser);
        Assertions.assertEquals(1, foundUser.getId());
    }

    @Test
    public void returnsNoUserIfNoUserWithIdExist() {
        Long testUserId = 1L;
        when(userRepository.findById(any(Long.class))).thenReturn(Optional.empty());
        UserEntity foundUser = usersServiceImpl.findUserById(testUserId).orElse(null);
        Assertions.assertNull(foundUser);
    }

    @Test
    public void throwsExceptionIfFindingUserByIdFails() {
        Long testUserId = 1L;
        when(userRepository.findById(any(Long.class))).thenThrow(RuntimeException.class);
        Assertions.assertThrows(UserFetchException.class, () -> usersServiceImpl.findUserById(testUserId));
    }

    @Test
    public void throwsUserFetchExceptionWhenInvalidEmailIsUsedForSearch() {
        Assertions.assertThrows(UserFetchException.class, () -> usersServiceImpl.findUserByEmail("invalidEmailAddress"));
    }

    @Test
    public void returnsAnEmptyObjectIfNoUserIsFound() {
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.empty());
        UserEntity foundUser = usersServiceImpl.findUserByEmail("testUser@example.com").orElse(null);
        Assertions.assertNull(foundUser);
    }

    @Test
    public void returnsFoundUser() {
        UserEntity foundUser = getUserEntity("johnDoe@example.com", "TestPassword@123");
        foundUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(foundUser));
        UserEntity returnedUser = usersServiceImpl.findUserByEmail("johnDoe@example.com").orElse(null);
        Assertions.assertNotNull(returnedUser);
        Assertions.assertEquals(1L, returnedUser.getId());
        Assertions.assertEquals("johnDoe@example.com", returnedUser.getUsername());
    }

    @Test
    public void updateUserEmailSuccessfully() {
        UserEntity existingUser = getUserEntity("old.email@example.com", "TestPassword@123");
        existingUser.setId(1L);
        UserEntity updatedUser = getUserEntity("new.email@example.com", "TestPassword@123");
        updatedUser.setId(1L);
        
        when(userRepository.findByEmail("old.email@example.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(UserEntity.class))).thenReturn(updatedUser);
        
        UserEntity result = usersServiceImpl.updateUserEmail("old.email@example.com", "new.email@example.com");
        Assertions.assertNotNull(result);
        Assertions.assertEquals("new.email@example.com", result.getUsername());
    }

    @Test
    public void throwsUserUpdateExceptionWhenExistingEmailIsInvalid() {
        Assertions.assertThrows(UserUpdateException.class, 
            () -> usersServiceImpl.updateUserEmail("invalidEmail", "new.email@example.com"));
    }

    @Test
    public void throwsUserUpdateExceptionWhenNewEmailIsInvalid() {
        Assertions.assertThrows(UserUpdateException.class, 
            () -> usersServiceImpl.updateUserEmail("old.email@example.com", "invalidEmail"));
    }

    @Test
    public void throwsUserUpdateExceptionWhenUserDoesNotExistForEmailUpdate() {
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());
        Assertions.assertThrows(UserUpdateException.class, 
            () -> usersServiceImpl.updateUserEmail("nonexistent@example.com", "new.email@example.com"));
    }

    @Test
    public void throwsUserUpdateExceptionWhenEmailUpdateFails() {
        UserEntity existingUser = getUserEntity("old.email@example.com", "TestPassword@123");
        existingUser.setId(1L);
        
        when(userRepository.findByEmail("old.email@example.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(UserEntity.class))).thenThrow(DataIntegrityViolationException.class);
        
        Assertions.assertThrows(UserUpdateException.class, 
            () -> usersServiceImpl.updateUserEmail("old.email@example.com", "new.email@example.com"));
    }

    @Test
    public void updateUserPasswordSuccessfully() {
        UserEntity existingUser = getUserEntity("john.doe@example.com", "OldPassword@123");
        existingUser.setId(1L);
        UserEntity updatedUser = getUserEntity("john.doe@example.com", "NewPassword@456");
        updatedUser.setId(1L);
        
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(UserEntity.class))).thenReturn(updatedUser);
        
        UserEntity result = usersServiceImpl.updateUserPassword("john.doe@example.com", "NewPassword@456");
        Assertions.assertNotNull(result);
        Assertions.assertEquals("NewPassword@456", result.getPassword());
    }

    @Test
    public void throwsUserUpdateExceptionWhenPasswordEmailIsInvalid() {
        Assertions.assertThrows(UserUpdateException.class, 
            () -> usersServiceImpl.updateUserPassword("invalidEmail", "NewPassword@123"));
    }

    @Test
    public void throwsUserUpdateExceptionWhenUserDoesNotExistForPasswordUpdate() {
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());
        Assertions.assertThrows(UserUpdateException.class, 
            () -> usersServiceImpl.updateUserPassword("nonexistent@example.com", "NewPassword@123"));
    }

    @Test
    public void throwsUserUpdateExceptionWhenNewPasswordMatchesExistingPassword() {
        UserEntity existingUser = getUserEntity("john.doe@example.com", "SamePassword@123");
        existingUser.setId(1L);
        
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(existingUser));
        
        Assertions.assertThrows(UserUpdateException.class, 
            () -> usersServiceImpl.updateUserPassword("john.doe@example.com", "SamePassword@123"));
    }

    @Test
    public void throwsUserUpdateExceptionWhenPasswordUpdateFails() {
        UserEntity existingUser = getUserEntity("john.doe@example.com", "OldPassword@123");
        existingUser.setId(1L);
        
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(UserEntity.class))).thenThrow(RuntimeException.class);
        
        Assertions.assertThrows(UserUpdateException.class, 
            () -> usersServiceImpl.updateUserPassword("john.doe@example.com", "NewPassword@456"));
    }

    @Test
    public void deleteUserSuccessfully() {
        UserEntity userToDelete = getUserEntity("john.doe@example.com", "TestPassword@123");
        userToDelete.setId(1L);
        
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(userToDelete));
        
        Assertions.assertDoesNotThrow(() -> usersServiceImpl.deleteUser("john.doe@example.com"));
    }

    @Test
    public void throwsUserDeletionExceptionWhenEmailIsInvalid() {
        Assertions.assertThrows(UserDeletionException.class, 
            () -> usersServiceImpl.deleteUser("invalidEmail"));
    }

    @Test
    public void throwsUserDeletionExceptionWhenUserDoesNotExistForDeletion() {
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());
        Assertions.assertThrows(UserDeletionException.class, 
            () -> usersServiceImpl.deleteUser("nonexistent@example.com"));
    }

    @Test
    public void throwsUserDeletionExceptionWhenUserDeletionFails() {
        UserEntity userToDelete = getUserEntity("john.doe@example.com", "TestPassword@123");
        userToDelete.setId(1L);
        
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(userToDelete));
        doThrow(new RuntimeException()).when(userRepository).deleteById(1L);
        
        Assertions.assertThrows(UserDeletionException.class, 
            () -> usersServiceImpl.deleteUser("john.doe@example.com"));
    }

    @Test
    public void loadsUserByUserName() {
        String testUsername = "testUser@example.com";
        UserEntity testUser = getUserEntity(testUsername, "TestPassword@123");
        when(userRepository.findByEmail(testUsername)).thenReturn(Optional.of(testUser));

        UserDetails foundUser = usersServiceImpl.loadUserByUsername(testUsername);

        Assertions.assertEquals(testUsername, foundUser.getUsername());
    }

    @Test
    public void throwsExceptionIfFindingUserFails() {
        String testUsername = "testUser@example.com";
        when(userRepository.findByEmail(testUsername)).thenThrow(RuntimeException.class);

        Assertions.assertThrows(UsernameNotFoundException.class, () -> usersServiceImpl.loadUserByUsername(testUsername));
    }

    @Test
    public void throwsExceptionIfNoUserIsFound() {
        String testUsername = "testUser@example.com";
        when(userRepository.findByEmail(testUsername)).thenReturn(Optional.empty());

        Assertions.assertThrows(UsernameNotFoundException.class, () -> usersServiceImpl.loadUserByUsername(testUsername));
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
