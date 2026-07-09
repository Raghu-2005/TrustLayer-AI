package com.atvp.auth.application.port;

import com.atvp.auth.domain.User;

import java.util.Optional;
import java.util.UUID;

/** Outbound port. Implemented by infrastructure.persistence.UserRepositoryAdapter. */
public interface UserRepository {
    User save(User user);
    Optional<User> findById(UUID id);
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
