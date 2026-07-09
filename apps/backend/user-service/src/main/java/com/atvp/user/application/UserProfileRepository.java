package com.atvp.user.application;

import com.atvp.user.domain.UserProfile;

import java.util.Optional;
import java.util.UUID;

public interface UserProfileRepository {
    UserProfile save(UserProfile profile);
    Optional<UserProfile> findByUserId(UUID userId);
}
