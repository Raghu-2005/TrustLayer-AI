package com.atvp.user.application;

import com.atvp.user.domain.UserProfile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * user-service never receives a "create profile" call from auth-service
 * directly (Phase 1 keeps the two services decoupled — no synchronous
 * inter-service call on the registration hot path, and the Kafka-based
 * auth.user-registered.v1 consumer lands in Phase 3 alongside the other
 * event consumers). Instead, a profile is lazily created on first access,
 * which is safe and idempotent since userId is the primary key.
 */
@Service
public class GetOrCreateProfileHandler {

    private final UserProfileRepository repository;
    private final Clock clock;

    public GetOrCreateProfileHandler(UserProfileRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public UserProfile handle(UUID userId, String fallbackDisplayName) {
        return repository.findByUserId(userId)
                .orElseGet(() -> repository.save(
                        UserProfile.createDefault(userId, fallbackDisplayName, Instant.now(clock))));
    }
}
