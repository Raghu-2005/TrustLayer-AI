package com.atvp.auth.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void issueNewFamily_createsFreshFamilyId() {
        RefreshToken token = RefreshToken.issueNewFamily(UUID.randomUUID(), "hash1", NOW, Duration.ofDays(7));

        assertThat(token.familyId()).isNotNull();
        assertThat(token.isUsed()).isFalse();
        assertThat(token.isRevoked()).isFalse();
        assertThat(token.isExpired(NOW)).isFalse();
        assertThat(token.isExpired(NOW.plus(Duration.ofDays(8)))).isTrue();
    }

    @Test
    void rotate_preservesFamilyIdAcrossRotations() {
        UUID userId = UUID.randomUUID();
        RefreshToken first = RefreshToken.issueNewFamily(userId, "hash1", NOW, Duration.ofDays(7));

        RefreshToken second = RefreshToken.rotate(userId, "hash2", first.familyId(), NOW.plusSeconds(10), Duration.ofDays(7));

        assertThat(second.familyId()).isEqualTo(first.familyId());
        assertThat(second.id()).isNotEqualTo(first.id());
    }

    @Test
    void markUsed_setsUsedAtAndIsUsedReturnsTrue() {
        RefreshToken token = RefreshToken.issueNewFamily(UUID.randomUUID(), "hash1", NOW, Duration.ofDays(7));
        assertThat(token.isUsed()).isFalse();

        token.markUsed(NOW.plusSeconds(5));

        assertThat(token.isUsed()).isTrue();
        assertThat(token.usedAt()).isEqualTo(NOW.plusSeconds(5));
    }

    @Test
    void revoke_setsRevokedAtAndIsRevokedReturnsTrue() {
        RefreshToken token = RefreshToken.issueNewFamily(UUID.randomUUID(), "hash1", NOW, Duration.ofDays(7));

        token.revoke(NOW.plusSeconds(5));

        assertThat(token.isRevoked()).isTrue();
    }
}
