package com.clone.airbnb.repositories;

import com.clone.airbnb.entities.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long>, UserRepositoryExtended {
    Optional<UserEntity> findByEmail(String email);
}
