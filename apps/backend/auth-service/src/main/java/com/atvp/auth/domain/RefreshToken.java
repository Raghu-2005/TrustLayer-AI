package com.atvp.auth.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * A single refresh token in a rotation "family". Every time a token is
 * redeemed, it is marked used and a new token is issued with the same
 * {@code familyId}. If a token is presented that is already marked used,
 * that is reuse — the whole family must be revoked (see
 * SECURITY-MODEL.md / TokenReuseDetectedException).
 */
public class RefreshToken {

    private final UUID id;
    private final UUID userId;
    private final String tokenHash;
    private final UUID familyId;
    private final Instant issuedAt;
    private final Instant expiresAt;
    private Instant usedAt;
    private Instant revokedAt;

    private RefreshToken(UUID id, UUID userId, String tokenHash, UUID familyId,
                          Instant issuedAt, Instant expiresAt, Instant usedAt, Instant revokedAt) {
        this.id = id;
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.familyId = familyId;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
        this.usedAt = usedAt;
        this.revokedAt = revokedAt;
    }

    /** Starts a brand-new token family (first login). */
    public static RefreshToken issueNewFamily(UUID userId, String tokenHash, Instant now, java.time.Duration ttl) {
        return new RefreshToken(UUID.randomUUID(), userId, tokenHash, UUID.randomUUID(),
                now, now.plus(ttl), null, null);
    }

    /** Issues the next token in an existing family (rotation on refresh). */
    public static RefreshToken rotate(UUID userId, String tokenHash, UUID familyId, Instant now, java.time.Duration ttl) {
        return new RefreshToken(UUID.randomUUID(), userId, tokenHash, familyId,
                now, now.plus(ttl), null, null);
    }

    public static RefreshToken reconstitute(UUID id, UUID userId, String tokenHash, UUID familyId,
                                             Instant issuedAt, Instant expiresAt, Instant usedAt, Instant revokedAt) {
        return new RefreshToken(id, userId, tokenHash, familyId, issuedAt, expiresAt, usedAt, revokedAt);
    }

    public boolean isExpired(Instant now) {
        return now.isAfter(expiresAt);
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public void markUsed(Instant now) {
        this.usedAt = now;
    }

    public void revoke(Instant now) {
        this.revokedAt = now;
    }

    public UUID id() { return id; }
    public UUID userId() { return userId; }
    public String tokenHash() { return tokenHash; }
    public UUID familyId() { return familyId; }
    public Instant issuedAt() { return issuedAt; }
    public Instant expiresAt() { return expiresAt; }
    public Instant usedAt() { return usedAt; }
    public Instant revokedAt() { return revokedAt; }
}
