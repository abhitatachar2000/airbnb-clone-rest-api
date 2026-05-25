package com.clone.airbnb.services.interfaces;

import java.util.List;
import java.util.Optional;

import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.auth.UserExistsException;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.exceptions.users.UserDeletionException;
import com.clone.airbnb.exceptions.users.UserFetchException;
import com.clone.airbnb.exceptions.users.UserUpdateException;
import jakarta.persistence.PersistenceException;

public interface UserServiceInterface {

	List<MinimalUserDTO> retrieveAllUsers() throws UserFetchException;

	UserEntity addNewUser(UserEntity newUser) throws UserExistsException, PersistenceException, UserCreationException;

	Optional<UserEntity> findUserById(Long id) throws UserFetchException;

	Optional<UserEntity> findUserByEmail(String email) throws UserFetchException;

	UserEntity updateUserEmail(String existingEmail, String updatedEmail) throws UserUpdateException;

	UserEntity updateUserPassword(String email, String newPassword) throws UserUpdateException;

	void deleteUser(String email) throws UserDeletionException;

}
