package com.atvp.auth.infrastructure.persistence;

import com.atvp.auth.application.port.OneTimeTokenStore;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
class OneTimeTokenStoreAdapter implements OneTimeTokenStore {

    private final OneTimeTokenJpaRepository jpaRepository;

    OneTimeTokenStoreAdapter(OneTimeTokenJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void store(UUID userId, String tokenHash, Purpose purpose, Instant expiresAt) {
        jpaRepository.save(new OneTimeTokenJpaEntity(UUID.randomUUID(), userId, tokenHash, purpose, expiresAt));
    }

    @Override
    @Transactional
    public Optional<UUID> consume(String tokenHash, Purpose purpose, Instant now) {
        Optional<OneTimeTokenJpaEntity> found = jpaRepository.findByTokenHashAndPurpose(tokenHash, purpose);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        OneTimeTokenJpaEntity entity = found.get();
        if (entity.getConsumedAt() != null) {
            return Optional.empty(); // already used
        }
        if (entity.getExpiresAt().isBefore(now)) {
            return Optional.empty(); // expired
        }
        entity.setConsumedAt(now);
        jpaRepository.save(entity);
        return Optional.of(entity.getUserId());
    }
}
