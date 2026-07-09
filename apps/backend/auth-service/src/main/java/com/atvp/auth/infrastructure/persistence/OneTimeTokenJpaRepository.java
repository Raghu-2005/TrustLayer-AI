package com.atvp.auth.infrastructure.persistence;

import com.atvp.auth.application.port.OneTimeTokenStore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OneTimeTokenJpaRepository extends JpaRepository<OneTimeTokenJpaEntity, UUID> {
    Optional<OneTimeTokenJpaEntity> findByTokenHashAndPurpose(String tokenHash, OneTimeTokenStore.Purpose purpose);
}
