package com.clone.airbnb.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.dto.UpdatePasswordDTO;
import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.exceptions.auth.UnauthorisedLoginException;
import com.clone.airbnb.exceptions.auth.UserExistsException;
import com.clone.airbnb.exceptions.users.*;
import com.clone.airbnb.security.PasswordManager;
import com.clone.airbnb.security.interfaces.CredentialsMatchService;
import jakarta.persistence.PersistenceException;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.*;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.repositories.UserRepository;
import com.clone.airbnb.services.interfaces.UserServiceInterface;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsersServiceImpl implements UserServiceInterface, UserDetailsService {
    private final UserRepository userRepository;
    private final Logger logger = LoggerFactory.getLogger(getClass());
    private final CredentialsMatchService credentialsMatchService;
    private final PasswordManager passwordManager;

    private final String EMAIL_UNIQUE_KEY = "uq_users_email";
    private final String USER_PERSISTENCE_EXCEPTION = "Could not persist new user with email address %s";
    private final String ALL_USER_FETCH_EXCEPTION = "Failed to fetch all the users";
    private final String FETCH_USER_BY_ID_EXCEPTION = "Failed to fetch user with id %s.";
    private final String FETCH_USER_BY_EMAIL_EXCEPTION = "Failed to fetch user with email %s";
    private final String USER_NOT_FOUND_EXCEPTION = "User not found";

    @Override
    public UserEntity addNewUser(UserEntity newUser) throws UserExistsException, PersistenceException, UserCreationException {
        try {
            UserEntity savedUser = userRepository.insert(newUser);
            logger.info("Successfully created new user with email {}", newUser.getUsername());
            return savedUser;
        } catch (DataIntegrityViolationException e) {
            return handleDataIntegrityViolationException(newUser, e);
        } catch (PersistenceException e) {
            logger.error("Could not persist the new user with email {} because {}", newUser.getUsername(), e.getMessage(), e);
            throw new PersistenceException(String.format(USER_PERSISTENCE_EXCEPTION, newUser.getUsername()), e);
        }
        catch (Exception e) {
            logger.error("Could not persist the new user with email {} because {}.", newUser.getUsername(), e.getMessage(), e);
            throw new UserCreationException(String.format(USER_PERSISTENCE_EXCEPTION, newUser.getUsername()), e);
        }
    }

    private @NonNull UserEntity handleDataIntegrityViolationException(UserEntity newUser, DataIntegrityViolationException e) throws UserExistsException, PersistenceException {
        String msg = e.getMessage() != null ? e.getMessage() : "";
        if (msg.contains(EMAIL_UNIQUE_KEY)) {
            return handleDuplicateUserScenario(newUser, e);
        }
        logger.error("Could not persist user {}: {}", newUser.getUsername(), e.getMessage(), e);
        throw new PersistenceException(String.format(USER_PERSISTENCE_EXCEPTION, newUser.getUsername()), e);
    }

    private @NonNull UserEntity handleDuplicateUserScenario(UserEntity newUser, DataIntegrityViolationException e) throws UserExistsException {
        logger.info("User with email {} already exists", newUser.getUsername());
        UserEntity storedUser = userRepository.findByEmail(newUser.getUsername()).orElse(null);
        if (storedUser != null && !storedUser.isEnabled()) {
            return enableAndSaveUser(newUser, storedUser);
        }
        logger.error("User with email {} already exists and is active.", newUser.getUsername(), e);
        throw new UserExistsException(
                String.format(USER_PERSISTENCE_EXCEPTION, newUser.getUsername(), e)
        );
    }

    private @NonNull UserEntity enableAndSaveUser(UserEntity newUser, UserEntity storedUser) {
        logger.info("Stored user with email {} is disabled. Updating and enabling user", newUser.getUsername());
        newUser.setId(storedUser.getId());
        newUser.setUserVersion(storedUser.getUserVersion() + 1);
        return userRepository.save(newUser);
    }

    @Override
    public List<MinimalUserDTO> retrieveAllUsers() throws UserFetchException {
        try {
            List<UserEntity> allUsers = userRepository.findAll();
            List<MinimalUserDTO> minimalUsers = new ArrayList<>();

            allUsers.stream().forEach(user -> {
                minimalUsers.add(new MinimalUserDTO(
                        user.getFirstName(),
                        user.getLastName(),
                        user.getDateOfBirth(),
                        user.getGender(),
                        user.getUsername()
                ));
            });
            return minimalUsers;
        } catch (Exception e) {
            logger.error("Could not fetch all users. Following exception occurred: {}", e.getMessage());
            throw new UserFetchException(ALL_USER_FETCH_EXCEPTION, e);
        }
    }

    @Override
    public Optional<UserEntity> findUserById(Long id) throws UserFetchException {
        try {
            return userRepository.findById(id);
        } catch (Exception e) {
            logger.error("Could not find user with id {}. The following error occurred: {}", id, e.getMessage(), e);
            throw new UserFetchException(String.format(FETCH_USER_BY_ID_EXCEPTION, id ), e);
        }
    }

    @Override
    public Optional<UserEntity> findUserByEmail(String email) throws UserFetchException {
        try {
            return userRepository.findByEmail(email);
        } catch (Exception e) {
            logger.error("Could not find user with email {}. The following error occurred: {}", email, e.getMessage(), e);
            throw new UserFetchException(String.format(FETCH_USER_BY_EMAIL_EXCEPTION, email), e);
        }
    }

    @Override
    public MinimalUserDTO updateUserEmail(UpdateUsernameDTO usernameDTO) throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException {
        try {
            UserEntity userEntity = userRepository.findByEmail(usernameDTO.getCurrentEmailAddress()).orElse(null);
            validateBeforeUsernameUpdate(usernameDTO, userEntity);
            userEntity.setEmail(usernameDTO.getNewEmailAddress());
            userEntity.setUpdateVersion(userEntity.getUpdateVersion() + 1);
            UserEntity updatedUser = userRepository.save(userEntity);
            return new MinimalUserDTO(updatedUser.getFirstName(), updatedUser.getLastName(), updatedUser.getDateOfBirth(), updatedUser.getGender(), updatedUser.getUsername());
        } catch (DisabledException | BadCredentialsException ex) {
            logger.error("Authentication failed when attempting to update credentials. {}", ex.getMessage(), ex);
            throw new UnauthorisedLoginException(String.format("Authentication failed when attempting to update credentials. %s", ex.getMessage()), ex);
        } catch (CredentialsUnchangedException ex) {
            logger.error(ex.getMessage(), ex);
            throw ex;
        } catch (Exception ex) {
            logger.error("Could not update email address. {}", ex.getMessage(), ex);
            throw new UserUpdateException(String.format("Could not update email address. %s", ex.getMessage()));
        }
    }

    private void validateBeforeUsernameUpdate(UpdateUsernameDTO usernameDTO, UserEntity userEntity) {
        if (userEntity == null) {
            /*
                This is a rare edge case (when the user is deleted from the Db directly). The user was validated at the time of the security context setting. So it is very unlikely that the user is not found.
                If the user is not found here, then it would mean this token doesn't correspond to a real, authenticated identity anymore, hence the user should receive a 401 response.
            */
            throw new BadCredentialsException(String.format("No user found with email %s", usernameDTO.getCurrentEmailAddress()));
        }
        if (!userEntity.isEnabled()) {
            throw new DisabledException(String.format("Cannot update the credentials of the user with email %s", usernameDTO.getCurrentEmailAddress()));
        }
        if (!credentialsMatchService.matchCredentials(usernameDTO.getPassword(), userEntity.getPassword())) {
            throw new BadCredentialsException(String.format("Authenticating user with email %s failed. Check credentials.", usernameDTO.getCurrentEmailAddress()));
        }
        if (userEntity.getUsername().equals(usernameDTO.getNewEmailAddress())) {
            throw new CredentialsUnchangedException("Did not update email address. Existing and new email address are the same");
        }
    }

    @Override
    public MinimalUserDTO updateUserPassword(UpdatePasswordDTO updatePasswordDTO) throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException {
        try {
            UserEntity userEntity = userRepository.findByEmail(updatePasswordDTO.getEmailAddress()).orElse(null);
            validateBeforePasswordUpdate(updatePasswordDTO, userEntity);
            userEntity.setPassword(passwordManager.encodePassword(updatePasswordDTO.getNewPassword()));
            userEntity.setUpdateVersion(userEntity.getUpdateVersion() + 1);
            UserEntity updatedUser = userRepository.save(userEntity);
            MinimalUserDTO minimalUser = new MinimalUserDTO(
                    updatedUser.getFirstName(),
                    updatedUser.getLastName(),
                    updatedUser.getDateOfBirth(),
                    updatedUser.getGender(),
                    updatedUser.getUsername()
            );
            return minimalUser;
        } catch (DisabledException | BadCredentialsException ex) {
            logger.error("Authentication failed when attempting to update credentials. {}", ex.getMessage(), ex);
            throw new UnauthorisedLoginException(String.format("Authentication failed when attempting to update credentials. %s", ex.getMessage()), ex);
        } catch (CredentialsUnchangedException ex) {
            logger.error(ex.getMessage(), ex);
            throw ex;
        } catch (Exception ex) {
            logger.error("Could not update email address. {}", ex.getMessage(), ex);
            throw new UserUpdateException(String.format("Could not update email address. %s", ex.getMessage()));
        }
    }

    private void validateBeforePasswordUpdate(UpdatePasswordDTO updatePasswordDTO, UserEntity userEntity) {
        if (userEntity == null) {
            throw new BadCredentialsException(String.format("No user found with email %s", updatePasswordDTO.getEmailAddress()));
        }
        if (!userEntity.isEnabled()) {
            throw new DisabledException(String.format("Cannot update the credentials of the user with email %s", updatePasswordDTO.getEmailAddress()));
        }
        if (!credentialsMatchService.matchCredentials(updatePasswordDTO.getCurrentPassword(), userEntity.getPassword())) {
            throw new BadCredentialsException(String.format("Authenticating user with email %s failed. Check credentials.", updatePasswordDTO.getEmailAddress()));
        }
        if (updatePasswordDTO.getCurrentPassword().equals(updatePasswordDTO.getNewPassword())) {
            throw new CredentialsUnchangedException("Did not update password. Existing and new passwords are the same");
        }
    }

    @Override
    public MinimalUserDTO deleteUser(UserEntity user) throws UserNotFoundException, UserDeletionException {
        try {
            UserEntity verifiedUser = userRepository.findById(user.getId()).orElse(null); // one more layer of verification.
            validateBeforeDelete(user, verifiedUser);
            verifiedUser.setEnabled(false);
            UserEntity deletedUser = userRepository.save(verifiedUser);
            MinimalUserDTO minimalUserDTO = new MinimalUserDTO(
                    deletedUser.getFirstName(),
                    deletedUser.getLastName(),
                    deletedUser.getDateOfBirth(),
                    deletedUser.getGender(),
                    deletedUser.getUsername()
            );
            return minimalUserDTO;
        } catch (UserNotFoundException ex) {
            logger.error(ex.getMessage(), ex);
            throw ex;
        } catch (Exception ex) {
            logger.error("Could not delete user. {}", ex.getMessage(), ex);
            throw new UserDeletionException(String.format("Could not delete user. %s", ex.getMessage()));
        }
    }

    private void validateBeforeDelete(UserEntity user, UserEntity verifiedUser) {
        if (verifiedUser == null) {
            logger.error(String.format("Could not delete user %s. User does not exist.", user.getUsername()));
            throw new UserNotFoundException(String.format("Could not delete user %s. User does not exist.", user.getUsername()));
        }
        if (!verifiedUser.isEnabled()) {
            logger.error(String.format("Could not delete user %s. User already deleted.", user.getUsername()));
            throw new UserNotFoundException(String.format("Could not delete user %s. User already deleted.", user.getUsername()));
        }
    }

    @Override
    public MinimalUserDTO getUserDetails(Long id) throws UserNotFoundException {
        UserEntity verifiedUser = findUserById(id).orElse(null);
        if (verifiedUser == null) {
                logger.error("User with id {} not found in the database", id);
                throw new UserNotFoundException(USER_NOT_FOUND_EXCEPTION);
        }
        return new MinimalUserDTO(verifiedUser.getFirstName(),
                verifiedUser.getLastName(),
                verifiedUser.getDateOfBirth(),
                verifiedUser.getGender(),
                verifiedUser.getUsername());
    }

    @Override
    public UserDetails loadUserByUsername(@NonNull String username) throws UsernameNotFoundException {
        return findUserByEmail(username).orElseThrow(() -> new UsernameNotFoundException(String.format(
                "User with username %s not found", username
        )));
    }
}
