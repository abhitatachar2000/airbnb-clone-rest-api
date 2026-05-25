package com.clone.airbnb.repositories;

import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.exceptions.users.UserCreationException;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.transaction.Transactional;
import org.hibernate.exception.ConstraintViolationException;

public class UserRepositoryExtendedImpl implements UserRepositoryExtended {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public UserEntity insert(UserEntity user) throws PersistenceException, UserCreationException {
        try {
            entityManager.persist(user);
            entityManager.flush(); // force immediate SQL execution
            return user;
        } catch (PersistenceException e) {
            throw e;
        } catch (Exception e) {
            throw new UserCreationException(String.format("New user %s creation failed. Following error occurred: %s", user.getUsername(), e.getMessage()), e);
        }
    }
}
