package com.atvp.auth.infrastructure.persistence;

import com.atvp.auth.domain.User;

/**
 * Hand-written mapper between the framework-free domain aggregate and its
 * JPA persistence shape. Kept explicit (rather than MapStruct-generated) so
 * the mapping is easy to audit line-by-line for a security-sensitive
 * aggregate like User.
 */
final class UserMapper {

    private UserMapper() {
    }

    static UserJpaEntity toEntity(User user, UserJpaEntity target) {
        UserJpaEntity entity = target != null ? target : new UserJpaEntity();
        entity.setId(user.id());
        entity.setEmail(user.email());
        entity.setPasswordHash(user.passwordHash());
        entity.setStatus(user.status());
        entity.setProvider(user.provider());
        entity.setRoles(user.roles());
        entity.setMfaSecretEncrypted(user.mfaSecretEncrypted());
        entity.setMfaEnabled(user.mfaEnabled());
        entity.setFailedLoginAttempts(user.failedLoginAttempts());
        entity.setLockedUntil(user.lockedUntil());
        entity.setCreatedAt(user.createdAt());
        entity.setUpdatedAt(user.updatedAt());
        return entity;
    }

    static User toDomain(UserJpaEntity entity) {
        return User.reconstitute(
                entity.getId(),
                entity.getEmail(),
                entity.getPasswordHash(),
                entity.getStatus(),
                entity.getProvider(),
                entity.getRoles(),
                entity.getMfaSecretEncrypted(),
                entity.isMfaEnabled(),
                entity.getFailedLoginAttempts(),
                entity.getLockedUntil(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
