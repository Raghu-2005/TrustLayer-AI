package com.atvp.verification.application.orchestration;

import com.atvp.verification.application.port.AiServicePort;
import com.atvp.verification.application.port.ClaimDraft;
import com.atvp.verification.application.port.ClaimRepository;
import com.atvp.verification.application.port.EvidenceCandidate;
import com.atvp.verification.application.port.EvidenceServicePort;
import com.atvp.verification.application.port.StanceJudgement;
import com.atvp.verification.application.port.VerificationReportRepository;
import com.atvp.verification.application.port.VerificationRequestRepository;
import com.atvp.verification.application.port.VerificationStreamPublisher;
import com.atvp.verification.domain.Claim;
import com.atvp.verification.domain.VerificationReport;
import com.atvp.verification.domain.VerificationRequest;
import com.atvp.verification.domain.scoring.ClaimScoreInput;
import com.atvp.verification.domain.scoring.ClaimScoreResult;
import com.atvp.verification.domain.scoring.EvidenceSignal;
import com.atvp.verification.domain.scoring.ScoringPolicy;
import com.atvp.verification.domain.scoring.SourceTier;
import com.atvp.verification.domain.scoring.Stance;
import com.atvp.verification.domain.scoring.TrustScoreCalculator;
import com.atvp.verification.domain.scoring.TrustScoreResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Runs the full pipeline for one verification request (HLD.md §5):
 * claim extraction -> per-claim evidence retrieval -> stance judging ->
 * deterministic scoring (TrustScoreCalculator) -> persisted report.
 *
 * Each claim is processed independently and a failure on one claim (e.g. an
 * evidence source timing out) degrades that claim to UNVERIFIABLE rather
 * than failing the whole request (LLD.md: "a claim that can't be verified
 * is marked UNVERIFIABLE, not a pipeline failure").
 */
@Component
public class VerificationOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(VerificationOrchestrator.class);

    private final VerificationRequestRepository requestRepository;
    private final ClaimRepository claimRepository;
    private final VerificationReportRepository reportRepository;
    private final AiServicePort aiService;
    private final EvidenceServicePort evidenceService;
    private final VerificationStreamPublisher streamPublisher;
    private final Clock clock;

    public VerificationOrchestrator(VerificationRequestRepository requestRepository,
                                     ClaimRepository claimRepository,
                                     VerificationReportRepository reportRepository,
                                     AiServicePort aiService,
                                     EvidenceServicePort evidenceService,
                                     VerificationStreamPublisher streamPublisher,
                                     Clock clock) {
        this.requestRepository = requestRepository;
        this.claimRepository = claimRepository;
        this.reportRepository = reportRepository;
        this.aiService = aiService;
        this.evidenceService = evidenceService;
        this.streamPublisher = streamPublisher;
        this.clock = clock;
    }

    @Async("verificationExecutor")
    public void runAsync(UUID requestId) {
        try {
            run(requestId);
        } catch (Exception e) {
            log.error("Verification pipeline failed for request {}", requestId, e);
            markFailed(requestId, e.getMessage());
        }
    }

    @Transactional
    void run(UUID requestId) {
        VerificationRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalStateException("Request disappeared mid-pipeline: " + requestId));

        request.markExtracting();
        requestRepository.save(request);

        List<ClaimDraft> drafts = aiService.extractClaims(request.rawText());
        List<Claim> claims = persistClaims(requestId, drafts);

        request.markVerifying();
        requestRepository.save(request);

        List<ClaimScoreResult> claimResults = new ArrayList<>();
        List<ClaimScoreInput> scoreInputs = new ArrayList<>();

        for (Claim claim : claims) {
            ClaimScoreInput input = buildScoreInput(claim);
            scoreInputs.add(input);
            ClaimScoreResult result = TrustScoreCalculator.scoreClaim(input);
            claimResults.add(result);
            streamPublisher.publishClaimResult(requestId, result);
        }

        TrustScoreResult trustScoreResult = TrustScoreCalculator.score(scoreInputs);
        String explanation = buildExplanation(trustScoreResult);

        VerificationReport report = new VerificationReport(
                requestId, trustScoreResult.trustScore(), claimResults, explanation, Instant.now(clock));
        reportRepository.save(report);

        request.markCompleted(Instant.now(clock));
        requestRepository.save(request);

        streamPublisher.publishCompleted(requestId, trustScoreResult.trustScore());
    }

    private List<Claim> persistClaims(UUID requestId, List<ClaimDraft> drafts) {
        List<Claim> claims = new ArrayList<>();
        int position = 0;
        for (ClaimDraft draft : drafts) {
            claims.add(new Claim(UUID.randomUUID(), requestId, draft.text(), draft.category(),
                    draft.certaintyWeight(), position++));
        }
        return claimRepository.saveAll(claims);
    }

    /**
     * For one claim: retrieve evidence, have ai-service judge each passage's
     * stance, convert to the scoring domain's EvidenceSignal shape, and
     * package it all into a ClaimScoreInput ready for TrustScoreCalculator.
     * If evidence retrieval or judging fails outright for this claim, it
     * degrades to an empty-evidence input (-> UNVERIFIABLE), never a thrown
     * exception that would abort the whole request.
     */
    private ClaimScoreInput buildScoreInput(Claim claim) {
        List<EvidenceSignal> signals;
        try {
            List<EvidenceCandidate> candidates = evidenceService.retrieveEvidence(claim.text(), claim.category());
            signals = judgeAndConvert(claim, candidates);
        } catch (Exception e) {
            log.warn("Evidence retrieval/judging failed for claim [{}], marking UNVERIFIABLE: {}",
                    claim.id(), e.getMessage());
            signals = List.of();
        }

        return new ClaimScoreInput(
                claim.id().toString(),
                claim.certaintyWeight(),
                signals,
                ScoringPolicy.expectedMinSources(claim.category()),
                ScoringPolicy.freshnessHalfLifeDays(claim.category())
        );
    }

    private List<EvidenceSignal> judgeAndConvert(Claim claim, List<EvidenceCandidate> candidates) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<String> passages = candidates.stream().map(EvidenceCandidate::passage).toList();
        List<StanceJudgement> judgements = aiService.judge(claim.text(), passages);

        List<EvidenceSignal> signals = new ArrayList<>();
        for (int i = 0; i < candidates.size() && i < judgements.size(); i++) {
            EvidenceCandidate candidate = candidates.get(i);
            Stance stance = parseStance(judgements.get(i).stance());
            SourceTier tier = parseTier(candidate.sourceTier());
            long ageInDays = candidate.publishedAt() == null
                    ? 365 // unknown publish date -> assume moderately aged rather than infinitely fresh
                    : Duration.between(candidate.publishedAt(), Instant.now(clock)).toDays();
            signals.add(new EvidenceSignal(candidate.credibility(), stance, tier, Math.max(0, ageInDays)));
        }
        return signals;
    }

    private Stance parseStance(String raw) {
        try {
            return Stance.valueOf(raw.toUpperCase().trim());
        } catch (Exception e) {
            return Stance.NEUTRAL;
        }
    }

    private SourceTier parseTier(String raw) {
        try {
            return SourceTier.valueOf(raw.toUpperCase().trim());
        } catch (Exception e) {
            return SourceTier.COMMUNITY;
        }
    }

    private String buildExplanation(TrustScoreResult result) {
        long hallucinations = result.claimResults().stream().filter(ClaimScoreResult::hallucinationFlagged).count();
        long unverifiable = result.claimResults().stream()
                .filter(c -> c.verdict() == com.atvp.verification.domain.scoring.ClaimVerdict.UNVERIFIABLE)
                .count();
        return String.format(
                "Overall trust score %.1f/100 across %d claim(s). %d flagged as likely hallucinations, %d unverifiable.",
                result.trustScore(), result.claimResults().size(), hallucinations, unverifiable);
    }

    private void markFailed(UUID requestId, String reason) {
        requestRepository.findById(requestId).ifPresent(request -> {
            request.markFailed(reason, Instant.now(clock));
            requestRepository.save(request);
        });
        streamPublisher.publishFailed(requestId, reason);
    }
}
