package com.atvp.verification.application.command;

import java.util.UUID;

/**
 * Published after a VerificationRequest is persisted. Deliberately an
 * in-process Spring ApplicationEvent, not a Kafka message — Phase 2 runs a
 * single verification-service instance's worker pool; promoting this to a
 * real Kafka topic (atvp.verification.submitted.v1, per docs/06-EVENT-MODEL.md)
 * is a Phase 3 change once there's more than one consumer that needs it
 * (Analytics/Audit), not a placeholder gap today.
 */
public record VerificationSubmittedEvent(UUID requestId) {
}
