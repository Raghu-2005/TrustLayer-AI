package com.atvp.auth.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores single-use, time-boxed tokens (email verification, password reset).
 * Only the hash is ever persisted — the raw token exists only in the email
 * sent to the user (see SECURITY-MODEL.md).
 */
public interface OneTimeTokenStore {

    enum Purpose { EMAIL_VERIFICATION, PASSWORD_RESET }

    void store(UUID userId, String tokenHash, Purpose purpose, Instant expiresAt);

    /**
     * Validates and atomically consumes a token. Returns the associated
     * userId if the token exists, matches the purpose, isn't expired, and
     * hasn't already been consumed. Returns empty otherwise. A consumed or
     * expired token can never be redeemed twice.
     */
    Optional<UUID> consume(String tokenHash, Purpose purpose, Instant now);
}
