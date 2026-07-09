package com.atvp.verification.domain.scoring;

/**
 * One retrieved piece of evidence's contribution to scoring a single claim.
 *
 * @param credibility   base credibility of the source, in [0, 1] (see SourceRanker in evidence-service)
 * @param stance        whether this evidence supports, contradicts, or is neutral toward the claim
 * @param tier          the source's credibility tier (drives the tier-bonus term)
 * @param ageInDays     age of the evidence's publish date at scoring time; used for freshness decay
 */
public record EvidenceSignal(double credibility, Stance stance, SourceTier tier, long ageInDays) {

    public EvidenceSignal {
        if (credibility < 0.0 || credibility > 1.0) {
            throw new IllegalArgumentException("credibility must be in [0,1], got " + credibility);
        }
        if (ageInDays < 0) {
            throw new IllegalArgumentException("ageInDays cannot be negative, got " + ageInDays);
        }
    }
}
