package com.clone.airbnb.repositories;

import com.clone.airbnb.entities.UserEntity;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

public class UserRepositoryExtendedImpl implements UserRepositoryExtended {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public UserEntity insert(UserEntity user) throws EntityExistsException {
        entityManager.persist(user);
        return user;
    }
}
