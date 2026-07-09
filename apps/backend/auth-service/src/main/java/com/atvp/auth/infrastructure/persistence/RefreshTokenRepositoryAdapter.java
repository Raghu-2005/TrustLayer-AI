package com.atvp.auth.infrastructure.persistence;

import com.atvp.auth.application.port.RefreshTokenRepository;
import com.atvp.auth.domain.RefreshToken;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
class RefreshTokenRepositoryAdapter implements RefreshTokenRepository {

    private final RefreshTokenJpaRepository jpaRepository;
    private final Clock clock;

    RefreshTokenRepositoryAdapter(RefreshTokenJpaRepository jpaRepository, Clock clock) {
        this.jpaRepository = jpaRepository;
        this.clock = clock;
    }

    @Override
    public RefreshToken save(RefreshToken token) {
        RefreshTokenJpaEntity existing = jpaRepository.findById(token.id()).orElse(null);
        return RefreshTokenMapper.toDomain(jpaRepository.save(RefreshTokenMapper.toEntity(token, existing)));
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash).map(RefreshTokenMapper::toDomain);
    }

    @Override
    public void revokeAllInFamily(UUID familyId) {
        jpaRepository.revokeFamily(familyId, Instant.now(clock));
    }

    @Override
    public void revokeAllForUser(UUID userId) {
        jpaRepository.revokeAllForUser(userId, Instant.now(clock));
    }
}
