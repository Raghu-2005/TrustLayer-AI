package com.atvp.verification.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Aggregate root for one submitted verification request. Framework-free
 * (see LLD.md layering rule) — persistence mapping lives in
 * infrastructure.persistence.
 */
public class VerificationRequest {

    private final UUID id;
    private final UUID ownerId;
    private final UUID orgId; // nullable - individual users have no org
    private final String rawText;
    private final String sourceModel; // nullable - caller may not disclose which LLM produced the text
    private VerificationStatus status;
    private final Instant createdAt;
    private Instant completedAt;
    private String failureReason;

    private VerificationRequest(UUID id, UUID ownerId, UUID orgId, String rawText, String sourceModel,
                                 VerificationStatus status, Instant createdAt, Instant completedAt,
                                 String failureReason) {
        this.id = id;
        this.ownerId = ownerId;
        this.orgId = orgId;
        this.rawText = rawText;
        this.sourceModel = sourceModel;
        this.status = status;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
        this.failureReason = failureReason;
    }

    public static VerificationRequest submit(UUID ownerId, UUID orgId, String rawText, String sourceModel, Instant now) {
        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException("rawText cannot be blank");
        }
        return new VerificationRequest(UUID.randomUUID(), ownerId, orgId, rawText, sourceModel,
                VerificationStatus.PENDING, now, null, null);
    }

    public static VerificationRequest reconstitute(UUID id, UUID ownerId, UUID orgId, String rawText,
                                                    String sourceModel, VerificationStatus status,
                                                    Instant createdAt, Instant completedAt, String failureReason) {
        return new VerificationRequest(id, ownerId, orgId, rawText, sourceModel, status, createdAt,
                completedAt, failureReason);
    }

    public void markExtracting() {
        requireStatus(VerificationStatus.PENDING);
        this.status = VerificationStatus.EXTRACTING;
    }

    public void markVerifying() {
        requireStatus(VerificationStatus.EXTRACTING);
        this.status = VerificationStatus.VERIFYING;
    }

    public void markCompleted(Instant now) {
        requireStatus(VerificationStatus.VERIFYING);
        this.status = VerificationStatus.COMPLETED;
        this.completedAt = now;
    }

    public void markFailed(String reason, Instant now) {
        this.status = VerificationStatus.FAILED;
        this.failureReason = reason;
        this.completedAt = now;
    }

    private void requireStatus(VerificationStatus expected) {
        if (this.status != expected) {
            throw new IllegalStateException(
                    "Cannot transition from " + this.status + "; expected current status " + expected);
        }
    }

    public UUID id() { return id; }
    public UUID ownerId() { return ownerId; }
    public UUID orgId() { return orgId; }
    public String rawText() { return rawText; }
    public String sourceModel() { return sourceModel; }
    public VerificationStatus status() { return status; }
    public Instant createdAt() { return createdAt; }
    public Instant completedAt() { return completedAt; }
    public String failureReason() { return failureReason; }
}
