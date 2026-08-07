package com.clone.airbnb.services.interfaces;

import java.util.List;
import java.util.Optional;

import com.clone.airbnb.dto.MinimalUserDTO;
import com.clone.airbnb.dto.UpdatePasswordDTO;
import com.clone.airbnb.dto.UpdateUsernameDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.auth.UnauthorisedLoginException;
import com.clone.airbnb.exceptions.auth.UserExistsException;
import com.clone.airbnb.exceptions.users.*;
import jakarta.persistence.PersistenceException;

public interface UserServiceInterface {

	List<MinimalUserDTO> retrieveAllUsers() throws UserFetchException;

	UserEntity addNewUser(UserEntity newUser) throws UserExistsException, PersistenceException, UserCreationException;

	Optional<UserEntity> findUserById(Long id) throws UserFetchException;

	Optional<UserEntity> findUserByEmail(String email) throws UserFetchException;

	MinimalUserDTO updateUserEmail(UpdateUsernameDTO usernameDTO) throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException;

	MinimalUserDTO updateUserPassword(UpdatePasswordDTO updatePasswordDTO) throws UnauthorisedLoginException, CredentialsUnchangedException, UserUpdateException;

	MinimalUserDTO deleteUser(UserEntity user) throws UserDeletionException;

	MinimalUserDTO getUserDetails(Long id) throws UserNotFoundException;

}
