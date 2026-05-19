package com.clone.airbnb.repositories;

import com.clone.airbnb.entities.UserEntity;
import jakarta.persistence.EntityExistsException;

public interface UserRepositoryExtended {
    UserEntity insert(UserEntity user) throws EntityExistsException;
}
