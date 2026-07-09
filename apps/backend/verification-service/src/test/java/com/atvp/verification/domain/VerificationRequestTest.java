package com.atvp.verification.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificationRequestTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void submit_startsInPendingStatus() {
        VerificationRequest request = VerificationRequest.submit(UUID.randomUUID(), null, "some AI response", "gpt-4o", NOW);

        assertThat(request.status()).isEqualTo(VerificationStatus.PENDING);
        assertThat(request.completedAt()).isNull();
    }

    @Test
    void submit_rejectsBlankText() {
        assertThatThrownBy(() -> VerificationRequest.submit(UUID.randomUUID(), null, "  ", "gpt-4o", NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void normalLifecycle_pendingToExtractingToVerifyingToCompleted() {
        VerificationRequest request = VerificationRequest.submit(UUID.randomUUID(), null, "text", null, NOW);

        request.markExtracting();
        assertThat(request.status()).isEqualTo(VerificationStatus.EXTRACTING);

        request.markVerifying();
        assertThat(request.status()).isEqualTo(VerificationStatus.VERIFYING);

        request.markCompleted(NOW.plusSeconds(30));
        assertThat(request.status()).isEqualTo(VerificationStatus.COMPLETED);
        assertThat(request.completedAt()).isEqualTo(NOW.plusSeconds(30));
    }

    @Test
    void markExtracting_rejectedIfNotPending() {
        VerificationRequest request = VerificationRequest.submit(UUID.randomUUID(), null, "text", null, NOW);
        request.markExtracting();

        assertThatThrownBy(request::markExtracting).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void markVerifying_rejectedIfNotExtracting() {
        VerificationRequest request = VerificationRequest.submit(UUID.randomUUID(), null, "text", null, NOW);

        assertThatThrownBy(request::markVerifying).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void markFailed_canHappenFromAnyStatus() {
        VerificationRequest request = VerificationRequest.submit(UUID.randomUUID(), null, "text", null, NOW);
        request.markFailed("ai-service unreachable", NOW.plusSeconds(5));

        assertThat(request.status()).isEqualTo(VerificationStatus.FAILED);
        assertThat(request.failureReason()).isEqualTo("ai-service unreachable");
        assertThat(request.completedAt()).isEqualTo(NOW.plusSeconds(5));
    }
}
