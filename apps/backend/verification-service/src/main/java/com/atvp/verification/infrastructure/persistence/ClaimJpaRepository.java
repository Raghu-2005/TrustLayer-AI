package com.atvp.verification.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimJpaRepository extends JpaRepository<ClaimJpaEntity, UUID> {
    List<ClaimJpaEntity> findByRequestIdOrderByPosition(UUID requestId);
}
