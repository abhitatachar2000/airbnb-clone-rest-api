package com.clone.airbnb.services;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.dto.UpdatePasswordDTO;
import com.clone.airbnb.security.PasswordManager;
import com.clone.airbnb.exceptions.auth.UnauthorisedLoginException;
import com.clone.airbnb.exceptions.auth.UserExistsException;
import com.clone.airbnb.exceptions.users.*;
import com.clone.airbnb.security.interfaces.CredentialsMatchService;
import jakarta.persistence.PersistenceException;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.repositories.UserRepository;


@ExtendWith(MockitoExtension.class)
public class UsersServiceImplTest {
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UsersServiceImpl usersServiceImpl;

    @Mock
    private CredentialsMatchService credentialsMatchService;

    @Mock
    private PasswordManager passwordManager;

    @Test
    public void newUserIsCreatedSuccessfully() throws UserExistsException, PersistenceException, UserCreationException {
        UserEntity newUser = getUserEntity("john.doe@example.com", "TestPassword@123");
        newUser.setId(1L);
        when(userRepository.insert(any(UserEntity.class))).thenReturn(newUser);

        UserEntity savedUser = usersServiceImpl.addNewUser(newUser);

        Assertions.assertNotNull(savedUser);
        Assertions.assertEquals(newUser.getId(), savedUser.getId());
        verify(userRepository).insert(any(UserEntity.class));
    }

    @Test
    public void storesTheUserWhenDuplicateUserIsCreatedForDisabledUser() throws UserExistsException, PersistenceException, UserCreationException {
        UserEntity duplicateUser = getUserEntity("john.doe@example.com", "TestPassword@123");
        duplicateUser.setId(1L);
        duplicateUser.setEnabled(false);

        UserEntity newUser = getUserEntity("john.doe@example.com", "NewPassword@123");

        when(userRepository.insert(any(UserEntity.class))).thenThrow(new DataIntegrityViolationException("uq_users_email constraint violated"));
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(duplicateUser));
        when(userRepository.save(any(UserEntity.class))).thenReturn(newUser);

        newUser.setUserVersion(2);
        UserEntity returnedUser = usersServiceImpl.addNewUser(newUser);

        Assertions.assertEquals(duplicateUser.getId(), returnedUser.getId());
        Assertions.assertEquals(newUser.getUsername(), returnedUser.getUsername());
        Assertions.assertEquals(newUser.getPassword(), returnedUser.getPassword());
        Assertions.assertEquals(duplicateUser.getUserVersion() + 1, returnedUser.getUserVersion());
    }

    @Test
    public void throwsUserExistsExceptionWhenInsertingDuplicateUser() throws UserExistsException, PersistenceException, UserCreationException {
        UserEntity duplicateUser = getUserEntity("john.doe@example.com", "TestPassword@123");
        when(userRepository.insert(any(UserEntity.class))).thenThrow(new DataIntegrityViolationException("uq_users_email constraint violated"));
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(duplicateUser));
        Assertions.assertThrows(UserExistsException.class, () -> usersServiceImpl.addNewUser(duplicateUser));
    }

    @Test
    public void throwsPersistenceExceptionWhenUserCreationFails() throws UserExistsException, PersistenceException, UserCreationException {
        UserEntity invalidUser = getUserEntity("invalidUserEmail", "TestPassword@123");
        when(userRepository.insert(any(UserEntity.class))).thenThrow(new DataIntegrityViolationException("Test DataIntegrityViolationException Exception"));
        Assertions.assertThrows(PersistenceException.class, () -> usersServiceImpl.addNewUser(invalidUser));
    }

    @Test
    public void catchesAndReThrowsPersistenceException() throws UserExistsException, PersistenceException, UserCreationException {
        UserEntity invalidUser = getUserEntity("invalidUserEmail", "TestPassword@123");
        when(userRepository.insert(any(UserEntity.class))).thenThrow(new PersistenceException("Test PersistenceException Exception"));
        Assertions.assertThrows(PersistenceException.class, () -> usersServiceImpl.addNewUser(invalidUser));
    }

    @Test
    public void thorwsExceptionWhenAnyOtherExceptionTakesPlace() throws UserExistsException, PersistenceException, UserCreationException {
        UserEntity invalidUser = getUserEntity("invalidUserEmail", "TestPassword@123");
        when(userRepository.insert(any(UserEntity.class))).thenThrow(new RuntimeException("Test RuntimeException Exception"));
        Assertions.assertThrows(Exception.class, () -> usersServiceImpl.addNewUser(invalidUser));
    }

    @Test
    public void returnsUserWhenUserWithIdExists() throws UserFetchException {
        Long testUserId = 1L;

        UserEntity testUser = getUserEntity("testUser@example.com", "TestPassword@123");
        testUser.setId(testUserId);
        when(userRepository.findById(any(Long.class))).thenReturn(Optional.of( testUser));

        UserEntity foundUser = usersServiceImpl.findUserById(testUserId).orElse(null);
        Assertions.assertNotNull(foundUser);
        Assertions.assertEquals(1, foundUser.getId());
    }

    @Test
    public void returnsNoUserIfNoUserWithIdExist() throws UserFetchException {
        Long testUserId = 1L;
        when(userRepository.findById(any(Long.class))).thenReturn(Optional.empty());
        UserEntity foundUser = usersServiceImpl.findUserById(testUserId).orElse(null);
        Assertions.assertNull(foundUser);
    }

    @Test
    public void throwsExceptionIfFindingUserByIdFails() throws UserFetchException {
        Long testUserId = 1L;
        when(userRepository.findById(any(Long.class))).thenThrow(RuntimeException.class);
        Assertions.assertThrows(UserFetchException.class, () -> usersServiceImpl.findUserById(testUserId));
    }

    @Test
    public void returnsAnEmptyObjectIfNoUserWithEmailIsFound() throws UserFetchException {
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.empty());
        UserEntity foundUser = usersServiceImpl.findUserByEmail("testUser@example.com").orElse(null);
        Assertions.assertNull(foundUser);
    }

    @Test
    public void returnsFoundUserIfUserWithEmailFound() throws UserFetchException {
        UserEntity foundUser = getUserEntity("johnDoe@example.com", "TestPassword@123");
        foundUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(foundUser));
        UserEntity returnedUser = usersServiceImpl.findUserByEmail("johnDoe@example.com").orElse(null);
        Assertions.assertNotNull(returnedUser);
        Assertions.assertEquals(1L, returnedUser.getId());
        Assertions.assertEquals("johnDoe@example.com", returnedUser.getUsername());
    }

    @Test
    public void throwsExceptionIfFindingUserByEmailFails() throws UserFetchException {
        Long testUserId = 1L;
        when(userRepository.findByEmail(any(String.class))).thenThrow(RuntimeException.class);
        Assertions.assertThrows(UserFetchException.class, () -> usersServiceImpl.findUserByEmail("test@example.com"));
    }

    @Test
    public void throwsUnauthorisedLoginExceptionWhenNoUserWithGivenEmailExists() throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException {
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.empty());
        UpdateUsernameDTO updateUsernameDTO = new UpdateUsernameDTO();
        updateUsernameDTO.setCurrentEmailAddress("test@example.com");
        updateUsernameDTO.setNewEmailAddress("newTest@example.com");
        updateUsernameDTO.setPassword("SomePassword@1234");
        Assertions.assertThrows(UnauthorisedLoginException.class,
                () -> usersServiceImpl.updateUserEmail(updateUsernameDTO));
    }

    @Test
    public void throwsUnauthorisedLoginExceptionWhenUserIsDisabled() throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        existingUser.setEnabled(false);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        UpdateUsernameDTO updateUsernameDTO = new UpdateUsernameDTO();
        updateUsernameDTO.setCurrentEmailAddress("test@example.com");
        updateUsernameDTO.setNewEmailAddress("newTest@example.com");
        updateUsernameDTO.setPassword("SomePassword@1234");
        Assertions.assertThrows(UnauthorisedLoginException.class,
                () -> usersServiceImpl.updateUserEmail(updateUsernameDTO));
    }

    @Test
    public void throwsUnauthorisedLoginExceptionWhenAuthenticationWithExistingCredentialsFail() throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        when(credentialsMatchService.matchCredentials(any(String.class), any(String.class))).thenReturn(false);
        UpdateUsernameDTO updateUsernameDTO = new UpdateUsernameDTO();
        updateUsernameDTO.setCurrentEmailAddress("test@example.com");
        updateUsernameDTO.setNewEmailAddress("newTest@example.com");
        updateUsernameDTO.setPassword("SomePassword@1234");
        Assertions.assertThrows(UnauthorisedLoginException.class,
            () -> usersServiceImpl.updateUserEmail(updateUsernameDTO));
    }

    @Test
    public void throwsCredentialsUnchangedExceptionWhenUsernameIsUnchanged() throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        when(credentialsMatchService.matchCredentials(any(String.class), any(String.class))).thenReturn(true);
        UpdateUsernameDTO updateUsernameDTO = new UpdateUsernameDTO();
        updateUsernameDTO.setCurrentEmailAddress("test@example.com");
        updateUsernameDTO.setNewEmailAddress("test@example.com");
        updateUsernameDTO.setPassword("SomePassword@1234");
        Assertions.assertThrows(CredentialsUnchangedException.class,
                () -> usersServiceImpl.updateUserEmail(updateUsernameDTO));
    }

    @Test
    public void throwsUserUpdateExceptionWhenSavingTheUpdatedUserFails() throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        when(credentialsMatchService.matchCredentials(any(String.class), any(String.class))).thenReturn(true);
        UpdateUsernameDTO updateUsernameDTO = new UpdateUsernameDTO();
        updateUsernameDTO.setCurrentEmailAddress("test@example.com");
        updateUsernameDTO.setNewEmailAddress("newTest@example.com");
        updateUsernameDTO.setPassword("SomePassword@1234");
        when(userRepository.save(any(UserEntity.class))).thenThrow(RuntimeException.class);
        Assertions.assertThrows(UserUpdateException.class,
                () -> usersServiceImpl.updateUserEmail(updateUsernameDTO));
    }

    @Test
    public void updatesUsernameOfTheUserSuccessfully() throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        when(credentialsMatchService.matchCredentials(any(String.class), any(String.class))).thenReturn(true);
        UpdateUsernameDTO updateUsernameDTO = new UpdateUsernameDTO();
        updateUsernameDTO.setCurrentEmailAddress("test@example.com");
        updateUsernameDTO.setNewEmailAddress("newTest@example.com");
        updateUsernameDTO.setPassword("SomePassword@1234");

        UserEntity updatedUser = getUserEntity("newTest@example.com", "SomePassword@123");
        updatedUser.setId(1L);
        when(userRepository.save(any(UserEntity.class))).thenReturn(updatedUser);

        MinimalUserDTO returnedUser = usersServiceImpl.updateUserEmail(updateUsernameDTO);
        Assertions.assertEquals(updateUsernameDTO.getNewEmailAddress(), returnedUser.getEmail());
    }

    @Test
    public void throwsUnauthorisedLoginExceptionWhenNoUserWithGivenEmailExistsForPassword() {
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.empty());
        UpdatePasswordDTO updatePasswordDTO = new UpdatePasswordDTO();
        updatePasswordDTO.setEmailAddress("test@example.com");
        updatePasswordDTO.setCurrentPassword("oldPassword@123");
        updatePasswordDTO.setNewPassword("newPassword@123");
        Assertions.assertThrows(UnauthorisedLoginException.class,
                () -> usersServiceImpl.updateUserPassword(updatePasswordDTO));
    }

    @Test
    public void throwsUnauthorisedLoginExceptionWhenUserIsDisabledForPassword() {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        existingUser.setEnabled(false);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        UpdatePasswordDTO updatePasswordDTO = new UpdatePasswordDTO();
        updatePasswordDTO.setEmailAddress("test@example.com");
        updatePasswordDTO.setCurrentPassword("oldPassword@123");
        updatePasswordDTO.setNewPassword("newPassword@123");
        Assertions.assertThrows(UnauthorisedLoginException.class,
                () -> usersServiceImpl.updateUserPassword(updatePasswordDTO));
    }

    @Test
    public void throwsUnauthorisedLoginExceptionWhenAuthenticationWithExistingCredentialsFailForPassword() {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        when(credentialsMatchService.matchCredentials(any(String.class), any(String.class))).thenReturn(false);
        UpdatePasswordDTO updatePasswordDTO = new UpdatePasswordDTO();
        updatePasswordDTO.setEmailAddress("test@example.com");
        updatePasswordDTO.setCurrentPassword("wrongPass@123");
        updatePasswordDTO.setNewPassword("newPass@123");
        Assertions.assertThrows(UnauthorisedLoginException.class,
                () -> usersServiceImpl.updateUserPassword(updatePasswordDTO));
    }

    @Test
    public void throwsCredentialsUnchangedExceptionWhenPasswordIsUnchanged() {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        when(credentialsMatchService.matchCredentials(any(String.class), any(String.class))).thenReturn(true);
        UpdatePasswordDTO updatePasswordDTO = new UpdatePasswordDTO();
        updatePasswordDTO.setEmailAddress("test@example.com");
        updatePasswordDTO.setCurrentPassword("samePass@123");
        updatePasswordDTO.setNewPassword("samePass@123");
        Assertions.assertThrows(CredentialsUnchangedException.class,
                () -> usersServiceImpl.updateUserPassword(updatePasswordDTO));
    }

    @Test
    public void throwsUserUpdateExceptionWhenSavingTheUpdatedUserFailsForPassword() {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        when(credentialsMatchService.matchCredentials(any(String.class), any(String.class))).thenReturn(true);
        UpdatePasswordDTO updatePasswordDTO = new UpdatePasswordDTO();
        updatePasswordDTO.setEmailAddress("test@example.com");
        updatePasswordDTO.setCurrentPassword("oldPass@123");
        updatePasswordDTO.setNewPassword("newPass@123");
        when(userRepository.save(any(UserEntity.class))).thenThrow(RuntimeException.class);
        Assertions.assertThrows(UserUpdateException.class,
                () -> usersServiceImpl.updateUserPassword(updatePasswordDTO));
    }

    @Test
    public void updatesPasswordOfTheUserSuccessfully() {
        UserEntity existingUser = getUserEntity("test@example.com", "SomePassword@123");
        existingUser.setId(1L);
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(existingUser));
        when(credentialsMatchService.matchCredentials(any(String.class), any(String.class))).thenReturn(true);
        UpdatePasswordDTO updatePasswordDTO = new UpdatePasswordDTO();
        updatePasswordDTO.setEmailAddress("test@example.com");
        updatePasswordDTO.setCurrentPassword("oldPass@123");
        updatePasswordDTO.setNewPassword("newPass@123");

        UserEntity updatedUser = getUserEntity("test@example.com", "encodedNewPass");
        updatedUser.setId(1L);
        when(passwordManager.encodePassword(any(String.class))).thenReturn("encodedNewPass");
        when(userRepository.save(any(UserEntity.class))).thenReturn(updatedUser);

        MinimalUserDTO returnedUser = usersServiceImpl.updateUserPassword(updatePasswordDTO);
        Assertions.assertEquals(updatePasswordDTO.getEmailAddress(), returnedUser.getEmail());
    }

    @Test
    public void throwsUserNotFoundExceptionWhenUserDoesNotExist() {
        UserEntity user = getUserEntity("test@example.com", "TestPassword@12345");
        user.setId(1L);
        when(userRepository.findById(any(Long.class))).thenReturn(Optional.empty());
        Assertions.assertThrows(UserNotFoundException.class, () -> usersServiceImpl.deleteUser(user));
    }

    @Test
    public void throwsUserNotFoundWhenTryingToDeleteAlreadyDeletedUser() {
        UserEntity user = getUserEntity("test@example.com", "TestPassword@12345");
        user.setId(1L);
        user.setEnabled(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        Assertions.assertThrows(UserNotFoundException.class, () -> usersServiceImpl.deleteUser(user));
    }

    @Test
    public void throwsUserDeletionExceptionWhenSaveFails() {
        UserEntity existingUser = getUserEntity("test@example.com", "TestPassword@12345");
        existingUser.setId(1L);
        existingUser.setEnabled(true);
        when(userRepository.findById(any(Long.class))).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(UserEntity.class))).thenThrow(RuntimeException.class);

        Assertions.assertThrows(UserDeletionException.class, () -> usersServiceImpl.deleteUser(existingUser));
    }

    @Test
    public void deletesUserSuccessfully() throws UserNotFoundException, UserDeletionException {
        UserEntity existingUser = getUserEntity("test@example.com", "TestPassword@12345");
        existingUser.setId(1L);
        existingUser.setEnabled(true);
        when(userRepository.findById(any(Long.class))).thenReturn(Optional.of(existingUser));

        UserEntity savedUser = getUserEntity("test@example.com", "TestPassword@12345");
        savedUser.setId(1L);
        savedUser.setEnabled(false);
        when(userRepository.save(any(UserEntity.class))).thenReturn(savedUser);

        MinimalUserDTO returnedUser = usersServiceImpl.deleteUser(existingUser);
        Assertions.assertEquals(existingUser.getUsername(), returnedUser.getEmail());
        verify(userRepository).save(any(UserEntity.class));
    }

    @Test
    public void throwsUserNotFoundExceptionIfUserWithIdIsNotFound() {
        Long id = 1L;
        when(usersServiceImpl.findUserById(id)).thenReturn(Optional.empty());
        Assertions.assertThrows(UserNotFoundException.class, () -> usersServiceImpl.getUserDetails(id));
    }

    @Test
    public void throwsUserFetchExceptionIfThrowsUpstream() {
        Long id = 1L;
        when(usersServiceImpl.findUserById(id)).thenThrow(UserFetchException.class);
        Assertions.assertThrows(UserFetchException.class, () -> usersServiceImpl.getUserDetails(id));
    }

    @Test
    public void returnsMinimalUserIfUserIsFoundWithGivenId() {
        Long id = 1L;
        UserEntity userEntity = getUserEntity("testUser@example.com", "testPassword@1234");
        when(usersServiceImpl.findUserById(id)).thenReturn(Optional.of(userEntity));
        MinimalUserDTO minimalUser = usersServiceImpl.getUserDetails(id);

        Assertions.assertNotNull(minimalUser);
        Assertions.assertEquals(userEntity.getUsername(), minimalUser.getEmail());
        Assertions.assertEquals(userEntity.getGender(), minimalUser.getGender());
        Assertions.assertEquals(userEntity.getDateOfBirth(), minimalUser.getDateOfBirth());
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
