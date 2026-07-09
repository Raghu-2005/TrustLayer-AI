package com.atvp.verification.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * claimResultsJson stores the full List<ClaimScoreResult> (see
 * domain.scoring) as a Jackson-serialized JSON string in a TEXT column
 * (not jsonb) — deliberately, to avoid needing a custom Hibernate
 * AttributeConverter/UserType for jsonb binding that couldn't be verified
 * at runtime while building this without Maven Central access. Migrating
 * to a real jsonb column with a proper converter is a natural Phase 3
 * follow-up once Analytics/Report services need to query into it directly
 * rather than just reading the whole blob back out (which is all
 * verification-service itself ever needs to do).
 */
@Entity
@Table(name = "verification_reports")
public class VerificationReportJpaEntity {

    @Id
    @Column(name = "request_id")
    private UUID requestId;

    @Column(name = "trust_score", nullable = false)
    private double trustScore;

    @Lob
    @Column(name = "claim_results_json", nullable = false)
    private String claimResultsJson;

    @Lob
    @Column(nullable = false)
    private String explanation;

    @Column(name = "computed_at", nullable = false)
    private Instant computedAt;

    protected VerificationReportJpaEntity() {
    }

    public UUID getRequestId() { return requestId; }
    public void setRequestId(UUID requestId) { this.requestId = requestId; }
    public double getTrustScore() { return trustScore; }
    public void setTrustScore(double trustScore) { this.trustScore = trustScore; }
    public String getClaimResultsJson() { return claimResultsJson; }
    public void setClaimResultsJson(String claimResultsJson) { this.claimResultsJson = claimResultsJson; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public Instant getComputedAt() { return computedAt; }
    public void setComputedAt(Instant computedAt) { this.computedAt = computedAt; }
}
