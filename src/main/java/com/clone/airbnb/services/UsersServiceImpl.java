package com.clone.airbnb.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.exceptions.auth.UserExistsException;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.PersistenceException;
import jakarta.validation.ConstraintViolationException;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.exceptions.users.UserDeletionException;
import com.clone.airbnb.exceptions.users.UserFetchException;
import com.clone.airbnb.exceptions.users.UserUpdateException;
import com.clone.airbnb.exceptions.users.UserNotFoundException;
import com.clone.airbnb.exceptions.users.PasswordUnchangedException;
import com.clone.airbnb.repositories.UserRepository;
import com.clone.airbnb.services.interfaces.UserServiceInterface;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsersServiceImpl implements UserServiceInterface, UserDetailsService {
    private final UserRepository userRepository;
    private final Logger logger = LoggerFactory.getLogger(getClass());

    @Override
    public UserEntity addNewUser(UserEntity newUser) throws UserExistsException, PersistenceException, UserCreationException {
        try {
            UserEntity savedUser = userRepository.insert(newUser);
            logger.info(String.format("Successfully created new user with email %s", newUser.getUsername()));
            return savedUser;
        } catch (DataIntegrityViolationException e) {
            String msg = e.getMessage() != null ? e.getMessage() : "";
            if (msg.contains("uq_users_email")) {
                logger.error(String.format("User with email %s already exists", newUser.getUsername()));
                throw new UserExistsException(
                        String.format("User with email %s already exists", newUser.getUsername())
                );
            }
            logger.error(String.format("Could not persist user %s: %s", newUser.getUsername(), e.getMessage()), e);
            throw new PersistenceException(
                    String.format("Could not persist user %s: %s", newUser.getUsername(), e.getMessage()), e
            );
        } catch (PersistenceException e) {
            logger.error(String.format("Could not persist the new user with email %s because %s", newUser.getUsername(), e.getMessage()));
            throw new PersistenceException(String.format("Could not persist the new user with email %s because %s", newUser.getUsername(), e.getMessage()), e);
        }
        catch (Exception e) {
            logger.error(String.format("Creating a new user with email %s failed.", newUser.getUsername()), e);
            throw new UserCreationException(String.format("Creating a new user with email %s failed.", newUser.getUsername()), e);
        }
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
            String errorMessage = String.format("Could not fetch all users. Following exception occurred: %s", e.getMessage());
            logger.error(errorMessage);
            throw new UserFetchException(e.getMessage(), e);
        }
    }

    @Override
    public Optional<UserEntity> findUserById(Long id) throws UserFetchException {
        try {
            return userRepository.findById(id);
        } catch (Exception e) {
            logger.error(String.format("Could not find user with id %s. The following error occurred: %s",
                    id,
                    e.getMessage()), e);
            throw new UserFetchException(String.format("Could not find user with id %s. The following error occurred: %s",
                    id,
                    e.getMessage()));
        }
    }

    @Override
    public Optional<UserEntity> findUserByEmail(String email) throws UserFetchException {
        try {
            return userRepository.findByEmail(email);
        } catch (Exception e) {
            logger.error(String.format("Could not find user with email %s. The following error occurred: %s",
                    email,
                    e.getMessage()), e);
            throw new UserFetchException(String.format("Could not find user with email %s. The following error occurred: %s",
                    email,
                    e.getMessage()));
        }
    }

    @Override
    public UserEntity updateUserEmail(String existingEmail, String updatedEmail)
            throws UserNotFoundException, UserUpdateException {
        try {
            UserEntity foundUser = findUserByEmail(existingEmail).orElse(null);
            if (foundUser == null) {
                throw new UserNotFoundException(String.format("Could not find existing user with email address %s.", existingEmail));
            }
            foundUser.setEmail(updatedEmail); // updating with the new email address
            return userRepository.save(foundUser);
        } catch (UserNotFoundException e) {
            throw e;
        } catch (Exception e) {
            logger.error(String.format(
                    "Could not update email for user %s. The following error occurred: %s",
                    existingEmail,
                    e.getMessage()), e);
            throw new UserUpdateException(String.format("Could not update email for user %s. The following error occurred: %s",
                    existingEmail,
                    e.getMessage()), e);
        }
    }

    @Override
    public UserEntity updateUserPassword(String email, String newPassword)
        throws UserNotFoundException, UserUpdateException, PasswordUnchangedException {
        try {
            UserEntity foundUser = userRepository.findByEmail(email).orElse(null);
            if (foundUser == null) {
                throw new UserNotFoundException(String.format("Could not find existing user with email %s.", email));
            }
            String existingPassword = foundUser.getPassword();
            if (existingPassword.equals(newPassword)) {
                throw new PasswordUnchangedException("Existing password and new password match.");
            }
            foundUser.setPassword(newPassword);
            return userRepository.save(foundUser);
        } catch (UserNotFoundException | PasswordUnchangedException e) {
            throw e;
        } catch (Exception e) {
            String error = String.format("Updating password for user %s failed. The following error occurred: %s",
                    email, e.getMessage());
            logger.error(error, e);
            throw new UserUpdateException(error, e);
        }
    }

    @Override
    public void deleteUser(String email) throws UserNotFoundException, UserDeletionException {
        try {
            UserEntity foundUser = userRepository.findByEmail(email).orElse(null);
            if (foundUser == null) {
                throw new UserNotFoundException(String.format("Could not find existing user with email %s.", email));
            }
            Long deleteUserId = foundUser.getId();
            userRepository.deleteById(deleteUserId);
        } catch (UserNotFoundException e) {
            throw e;
        } catch (Exception e) {
            logger.error(String.format("Deleting %s user failed. The following error occurred %s.", email, e.getMessage()), e);
            throw new UserDeletionException(
                    String.format("Deleting %s user failed. The following error occurred %s.", email, e.getMessage()), e
            );
        }
    }

    @Override
    public UserDetails loadUserByUsername(@NonNull String username) throws UsernameNotFoundException {
        return findUserByEmail(username).orElseThrow(() -> new UsernameNotFoundException(String.format(
                "User with username %s not found", username
        )));
    }
}
