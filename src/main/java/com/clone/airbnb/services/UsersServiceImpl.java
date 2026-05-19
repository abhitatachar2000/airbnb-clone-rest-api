package com.clone.airbnb.services;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.persistence.EntityExistsException;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.exceptions.users.UserDeletionException;
import com.clone.airbnb.exceptions.users.UserFetchException;
import com.clone.airbnb.exceptions.users.UserUpdateException;
import com.clone.airbnb.repositories.UserRepository;
import com.clone.airbnb.services.interfaces.UserServiceInterface;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsersServiceImpl implements UserServiceInterface, UserDetailsService {
    private final UserRepository userRepository;
    private final Logger logger = LoggerFactory.getLogger(getClass());

    @Override
    public UserEntity addNewUser(UserEntity newUser) throws UserCreationException {
        try {
            UserEntity savedUser = userRepository.insert(newUser);
            logger.info(String.format("Successfully created new user with email %s", newUser.getUsername()));
            return savedUser;
        } catch (EntityExistsException e) {
            throw e;
        }
        catch (Exception e) {
            logger.error(String.format("Creating a new user with email %s failed.", newUser.getUsername()), e);
            throw new UserCreationException(String.format("Creating a new user with email %s failed.", newUser.getUsername()));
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
            if (!isValidEmail(email)) {
                throw new RuntimeException(String.format("Invalid email %s provided for search.", email));
            }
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
            throws UserUpdateException {
        try {
            if (!isValidEmail(existingEmail) || !isValidEmail(updatedEmail)) {
                throw new RuntimeException("Could not process email update. Invalid email (existing or new) provided.");
            }
            UserEntity foundUser = findUserByEmail(existingEmail).orElse(null);
            if (foundUser == null) {
                throw new RuntimeException(String.format("Could not find existing user with email address %s.", existingEmail));
            }
            foundUser.setEmail(updatedEmail); // updating with the new email address
            return userRepository.save(foundUser);
        } catch (Exception e) {
            logger.error(String.format(
                    "Could not update email for user %s. The following error occurred: %s",
                    existingEmail,
                    e.getMessage()), e);
            throw new UserUpdateException(String.format("Could not update email for user %s. The following error occurred: ",
                    existingEmail,
                    e.getMessage()));
        }
    }

    @Override
    public UserEntity updateUserPassword(String email, String newPassword)
        throws UserUpdateException {
        try {
            if (!isValidEmail(email)) {
                throw new RuntimeException(String.format("Provided email %s is invalid.", email));
            }
            UserEntity foundUser = userRepository.findByEmail(email).orElse(null);
            if (foundUser == null) {
                throw new RuntimeException(String.format("Could not find existing user with email %s.", email));
            }
            String existingPassword = foundUser.getPassword();
            if (existingPassword.equals(newPassword)) {
                throw new RuntimeException("Existing password and new password match.");
            }
            foundUser.setPassword(newPassword);
            return userRepository.save(foundUser);
        } catch (Exception e) {
            String error = String.format("Updating password for user %s failed. The following error occurred: %s",
                    email, e.getMessage());
            logger.error(error, e);
            throw new UserUpdateException(error);
        }
    }

    @Override
    public void deleteUser(String email) throws UserDeletionException {
        try {
            if (!isValidEmail(email)) {
                throw new RuntimeException(String.format("Provided email %s is invalid.", email));
            }
            UserEntity foundUser = userRepository.findByEmail(email).orElse(null);
            if (foundUser == null) {
                throw new RuntimeException(String.format("Could not find existing user with email %s.", email));
            }
            Long deleteUserId = foundUser.getId();
            userRepository.deleteById(deleteUserId);
        } catch (Exception e) {
            logger.error(String.format("Deleting %s user failed. The following error occurred %s.", email, e.getMessage()));
            throw new UserDeletionException(
                    String.format("Deleting %s user failed. The following error occurred %s.", email, e.getMessage())
            );
        }
    }

    @Override
    public UserDetails loadUserByUsername(@NonNull String username) throws UsernameNotFoundException {
        try {
            return findUserByEmail(username).orElseThrow(() -> new RuntimeException(String.format(
                    "User with username %s not found", username
            )));
        } catch (Exception exp) {
            throw new UsernameNotFoundException(String.format("Could not load user, following error occurred: %s",
                   exp.getMessage()));
        }
    }

    private boolean isValidEmail(String email) {
        if (email == null) return false;
        Pattern emailPattern = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$");
        Matcher matcher = emailPattern.matcher(email);
        return matcher.matches();
    }
}
