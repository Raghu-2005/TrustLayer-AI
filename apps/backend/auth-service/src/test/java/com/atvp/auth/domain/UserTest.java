package com.atvp.auth.domain;

import com.atvp.auth.domain.exception.InvalidMfaCodeException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void registerLocal_startsPendingVerificationWithIndividualRole() {
        User user = User.registerLocal("Test@Example.com", "hash", NOW);

        assertThat(user.email()).isEqualTo("test@example.com"); // normalized
        assertThat(user.status()).isEqualTo(UserStatus.PENDING_VERIFICATION);
        assertThat(user.roles()).containsExactly(Role.INDIVIDUAL);
        assertThat(user.provider()).isEqualTo(AuthProvider.LOCAL);
        assertThat(user.isActive()).isFalse();
    }

    @Test
    void registerOAuth_isImmediatelyActive() {
        User user = User.registerOAuth("oauth@example.com", AuthProvider.GOOGLE, NOW);

        assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.passwordHash()).isNull();
        assertThat(user.isActive()).isTrue();
    }

    @Test
    void markEmailVerified_transitionsPendingToActive() {
        User user = User.registerLocal("a@b.com", "hash", NOW);
        user.markEmailVerified(NOW.plusSeconds(60));

        assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void markEmailVerified_isNoOpIfAlreadyActive() {
        User user = User.registerOAuth("a@b.com", AuthProvider.GITHUB, NOW);
        user.markEmailVerified(NOW.plusSeconds(60));

        assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void registerFailedLogin_locksAccountAfterMaxAttempts() {
        User user = User.registerLocal("a@b.com", "hash", NOW);

        for (int i = 0; i < 4; i++) {
            user.registerFailedLogin(NOW, 5, Duration.ofMinutes(15));
            assertThat(user.isLocked(NOW)).isFalse();
        }
        user.registerFailedLogin(NOW, 5, Duration.ofMinutes(15));

        assertThat(user.failedLoginAttempts()).isEqualTo(5);
        assertThat(user.isLocked(NOW)).isTrue();
        assertThat(user.isLocked(NOW.plus(Duration.ofMinutes(16)))).isFalse();
    }

    @Test
    void registerSuccessfulLogin_resetsFailedAttemptsAndUnlocks() {
        User user = User.registerLocal("a@b.com", "hash", NOW);
        user.registerFailedLogin(NOW, 5, Duration.ofMinutes(15));
        user.registerFailedLogin(NOW, 5, Duration.ofMinutes(15));

        user.registerSuccessfulLogin(NOW);

        assertThat(user.failedLoginAttempts()).isZero();
        assertThat(user.isLocked(NOW)).isFalse();
    }

    @Test
    void confirmMfaEnrollment_succeedsWhenVerifierPasses() {
        User user = User.registerLocal("a@b.com", "hash", NOW);
        user.beginMfaEnrollment("encrypted-secret");

        user.confirmMfaEnrollment(secret -> secret.equals("encrypted-secret"));

        assertThat(user.mfaEnabled()).isTrue();
    }

    @Test
    void confirmMfaEnrollment_throwsWhenVerifierFails() {
        User user = User.registerLocal("a@b.com", "hash", NOW);
        user.beginMfaEnrollment("encrypted-secret");

        assertThatThrownBy(() -> user.confirmMfaEnrollment(secret -> false))
                .isInstanceOf(InvalidMfaCodeException.class);
        assertThat(user.mfaEnabled()).isFalse();
    }

    @Test
    void confirmMfaEnrollment_throwsIfEnrollmentNeverStarted() {
        User user = User.registerLocal("a@b.com", "hash", NOW);

        assertThatThrownBy(() -> user.confirmMfaEnrollment(secret -> true))
                .isInstanceOf(IllegalStateException.class);
    }
}
