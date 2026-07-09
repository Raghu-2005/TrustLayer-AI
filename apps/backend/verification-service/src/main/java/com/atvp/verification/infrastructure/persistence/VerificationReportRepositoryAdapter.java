package com.atvp.verification.infrastructure.persistence;

import com.atvp.verification.application.port.VerificationReportRepository;
import com.atvp.verification.domain.VerificationReport;
import com.atvp.verification.domain.scoring.ClaimScoreResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class VerificationReportRepositoryAdapter implements VerificationReportRepository {

    private final VerificationReportJpaRepository jpaRepository;
    private final ObjectMapper objectMapper;

    VerificationReportRepositoryAdapter(VerificationReportJpaRepository jpaRepository, ObjectMapper objectMapper) {
        this.jpaRepository = jpaRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public VerificationReport save(VerificationReport report) {
        try {
            VerificationReportJpaEntity entity = new VerificationReportJpaEntity();
            entity.setRequestId(report.requestId());
            entity.setTrustScore(report.trustScore());
            entity.setClaimResultsJson(objectMapper.writeValueAsString(report.claimResults()));
            entity.setExplanation(report.explanation());
            entity.setComputedAt(report.computedAt());
            return toDomain(jpaRepository.save(entity));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize verification report claim results", e);
        }
    }

    @Override
    public Optional<VerificationReport> findByRequestId(UUID requestId) {
        return jpaRepository.findById(requestId).map(this::toDomain);
    }

    private VerificationReport toDomain(VerificationReportJpaEntity e) {
        try {
            List<ClaimScoreResult> claimResults = objectMapper.readValue(
                    e.getClaimResultsJson(), objectMapper.getTypeFactory()
                            .constructCollectionType(List.class, ClaimScoreResult.class));
            return new VerificationReport(e.getRequestId(), e.getTrustScore(), claimResults,
                    e.getExplanation(), e.getComputedAt());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to deserialize verification report claim results", ex);
        }
    }
}
