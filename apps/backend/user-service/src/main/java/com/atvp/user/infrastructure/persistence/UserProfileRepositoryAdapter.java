package com.atvp.user.infrastructure.persistence;

import com.atvp.user.application.UserProfileRepository;
import com.atvp.user.domain.UserProfile;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class UserProfileRepositoryAdapter implements UserProfileRepository {

    private final UserProfileJpaRepository jpaRepository;

    UserProfileRepositoryAdapter(UserProfileJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public UserProfile save(UserProfile profile) {
        UserProfileJpaEntity entity = jpaRepository.findById(profile.userId()).orElseGet(UserProfileJpaEntity::new);
        entity.setUserId(profile.userId());
        entity.setDisplayName(profile.displayName());
        entity.setTimezone(profile.timezone());
        entity.setPreferredLocale(profile.preferredLocale());
        entity.setDarkModeEnabled(profile.darkModeEnabled());
        entity.setCreatedAt(profile.createdAt());
        entity.setUpdatedAt(profile.updatedAt());
        UserProfileJpaEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<UserProfile> findByUserId(UUID userId) {
        return jpaRepository.findById(userId).map(this::toDomain);
    }

    private UserProfile toDomain(UserProfileJpaEntity entity) {
        return UserProfile.reconstitute(entity.getUserId(), entity.getDisplayName(), entity.getTimezone(),
                entity.getPreferredLocale(), entity.isDarkModeEnabled(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
