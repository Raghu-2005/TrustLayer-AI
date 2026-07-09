package com.atvp.auth.infrastructure.persistence;

import com.atvp.auth.domain.RefreshToken;

final class RefreshTokenMapper {

    private RefreshTokenMapper() {
    }

    static RefreshTokenJpaEntity toEntity(RefreshToken token, RefreshTokenJpaEntity target) {
        RefreshTokenJpaEntity entity = target != null ? target : new RefreshTokenJpaEntity();
        entity.setId(token.id());
        entity.setUserId(token.userId());
        entity.setTokenHash(token.tokenHash());
        entity.setFamilyId(token.familyId());
        entity.setIssuedAt(token.issuedAt());
        entity.setExpiresAt(token.expiresAt());
        entity.setUsedAt(token.usedAt());
        entity.setRevokedAt(token.revokedAt());
        return entity;
    }

    static RefreshToken toDomain(RefreshTokenJpaEntity entity) {
        return RefreshToken.reconstitute(
                entity.getId(), entity.getUserId(), entity.getTokenHash(), entity.getFamilyId(),
                entity.getIssuedAt(), entity.getExpiresAt(), entity.getUsedAt(), entity.getRevokedAt());
    }
}
