package com.atvp.verification.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VerificationRequestJpaRepository extends JpaRepository<VerificationRequestJpaEntity, UUID> {
}
