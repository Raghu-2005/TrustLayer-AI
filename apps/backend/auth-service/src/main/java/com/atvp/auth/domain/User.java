package com.atvp.auth.domain;

import com.atvp.auth.domain.exception.InvalidMfaCodeException;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Aggregate root for a platform identity. Deliberately has zero Spring/JPA
 * annotations (see LLD.md §1 layering rule) — persistence mapping lives in
 * {@code infrastructure.persistence.UserJpaEntity} + a hand-written mapper.
 *
 * All state transitions are guarded by methods on this class so invalid
 * states (e.g. activating a deactivated account, enabling MFA twice) can
 * never be constructed from outside the aggregate.
 */
public class User {

    private final UUID id;
    private final String email;
    private String passwordHash;
    private UserStatus status;
    private final AuthProvider provider;
    private Set<Role> roles;
    private String mfaSecretEncrypted;
    private boolean mfaEnabled;
    private int failedLoginAttempts;
    private Instant lockedUntil;
    private final Instant createdAt;
    private Instant updatedAt;

    private User(UUID id, String email, String passwordHash, UserStatus status,
                 AuthProvider provider, Set<Role> roles, String mfaSecretEncrypted,
                 boolean mfaEnabled, int failedLoginAttempts, Instant lockedUntil,
                 Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.status = status;
        this.provider = provider;
        this.roles = new HashSet<>(roles);
        this.mfaSecretEncrypted = mfaSecretEncrypted;
        this.mfaEnabled = mfaEnabled;
        this.failedLoginAttempts = failedLoginAttempts;
        this.lockedUntil = lockedUntil;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** Factory for a brand-new local (email/password) registration. */
    public static User registerLocal(String email, String passwordHash, Instant now) {
        return new User(
                UUID.randomUUID(),
                email.toLowerCase().trim(),
                passwordHash,
                UserStatus.PENDING_VERIFICATION,
                AuthProvider.LOCAL,
                EnumSet.of(Role.INDIVIDUAL),
                null,
                false,
                0,
                null,
                now,
                now
        );
    }

    /** Factory for a first-time OAuth login (no local password). */
    public static User registerOAuth(String email, AuthProvider provider, Instant now) {
        return new User(
                UUID.randomUUID(),
                email.toLowerCase().trim(),
                null,
                UserStatus.ACTIVE, // OAuth providers have already verified the email
                provider,
                EnumSet.of(Role.INDIVIDUAL),
                null,
                false,
                0,
                null,
                now,
                now
        );
    }

    /** Reconstitutes a User from persisted state. Used only by the persistence mapper. */
    public static User reconstitute(UUID id, String email, String passwordHash, UserStatus status,
                                     AuthProvider provider, Set<Role> roles, String mfaSecretEncrypted,
                                     boolean mfaEnabled, int failedLoginAttempts, Instant lockedUntil,
                                     Instant createdAt, Instant updatedAt) {
        return new User(id, email, passwordHash, status, provider, roles, mfaSecretEncrypted,
                mfaEnabled, failedLoginAttempts, lockedUntil, createdAt, updatedAt);
    }

    public void markEmailVerified(Instant now) {
        if (status == UserStatus.PENDING_VERIFICATION) {
            this.status = UserStatus.ACTIVE;
            this.updatedAt = now;
        }
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public void registerFailedLogin(Instant now, int maxAttempts, java.time.Duration lockoutDuration) {
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockedUntil = now.plus(lockoutDuration);
        }
        this.updatedAt = now;
    }

    public void registerSuccessfulLogin(Instant now) {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.updatedAt = now;
    }

    public void changePasswordHash(String newHash, Instant now) {
        this.passwordHash = newHash;
        this.updatedAt = now;
    }

    public void beginMfaEnrollment(String encryptedSecret) {
        this.mfaSecretEncrypted = encryptedSecret;
        this.mfaEnabled = false;
    }

    /**
     * Confirms MFA enrollment. The caller supplies a verifier predicate
     * (decrypt secret + check TOTP code) so this domain class never needs to
     * know about crypto/TOTP libraries directly.
     */
    public void confirmMfaEnrollment(Predicate<String> totpVerifier) {
        if (mfaSecretEncrypted == null) {
            throw new IllegalStateException("MFA enrollment was not started for user " + id);
        }
        if (!totpVerifier.test(mfaSecretEncrypted)) {
            throw new InvalidMfaCodeException();
        }
        this.mfaEnabled = true;
    }

    public UUID id() { return id; }
    public String email() { return email; }
    public String passwordHash() { return passwordHash; }
    public UserStatus status() { return status; }
    public AuthProvider provider() { return provider; }
    public Set<Role> roles() { return Set.copyOf(roles); }
    public String mfaSecretEncrypted() { return mfaSecretEncrypted; }
    public boolean mfaEnabled() { return mfaEnabled; }
    public int failedLoginAttempts() { return failedLoginAttempts; }
    public Instant lockedUntil() { return lockedUntil; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
    public boolean isActive() { return status == UserStatus.ACTIVE; }
}
