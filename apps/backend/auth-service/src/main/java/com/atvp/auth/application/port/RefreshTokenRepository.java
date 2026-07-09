package com.atvp.auth.application.port;

import com.atvp.auth.domain.RefreshToken;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository {
    RefreshToken save(RefreshToken token);
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    void revokeAllInFamily(UUID familyId);
    /** Revokes every active refresh token for a user, across all families (e.g. on password reset). */
    void revokeAllForUser(UUID userId);
}
