package com.atvp.user.application;

import com.atvp.kernel.exception.NotFoundException;
import com.atvp.user.domain.UserProfile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class UpdateProfileHandler {

    private final UserProfileRepository repository;
    private final Clock clock;

    UpdateProfileHandler(UserProfileRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public UserProfile handle(UUID userId, UpdateProfileRequestData data) {
        UserProfile profile = repository.findByUserId(userId)
                .orElseThrow(() -> NotFoundException.of("UserProfile", userId));
        profile.update(data.displayName(), data.timezone(), data.preferredLocale(),
                data.darkModeEnabled(), Instant.now(clock));
        return repository.save(profile);
    }
}
