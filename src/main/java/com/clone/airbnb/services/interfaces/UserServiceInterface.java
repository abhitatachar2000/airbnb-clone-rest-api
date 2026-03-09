package com.clone.airbnb.services.interfaces;

import java.util.Optional;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.exceptions.users.UserDeletionException;
import com.clone.airbnb.exceptions.users.UserFetchException;
import com.clone.airbnb.exceptions.users.UserUpdateException;

public interface UserServiceInterface {

	UserEntity addNewUser(UserEntity newUser) throws UserCreationException;

	Optional<UserEntity> findUserById(Long id) throws UserFetchException;

	Optional<UserEntity> findUserByEmail(String email) throws UserFetchException;

	UserEntity updateUserEmail(String existingEmail, String updatedEmail) throws UserUpdateException;

	UserEntity updateUserPassword(String email, String newPassword) throws UserUpdateException;

	void deleteUser(String email) throws UserDeletionException;

}
