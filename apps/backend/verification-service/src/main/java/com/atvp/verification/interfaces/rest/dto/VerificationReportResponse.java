package com.atvp.verification.interfaces.rest.dto;

import com.atvp.verification.application.query.VerificationView;
import com.atvp.verification.domain.scoring.ClaimScoreResult;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record VerificationReportResponse(
        String requestId,
        String status,
        Double trustScore,
        List<ClaimVerdictResponse> claims,
        String explanation,
        String completedAt
) {
    public static VerificationReportResponse from(VerificationView view) {
        Map<String, ClaimScoreResult> resultsByClaimId = view.report() == null
                ? Map.of()
                : view.report().claimResults().stream()
                        .collect(Collectors.toMap(ClaimScoreResult::claimId, r -> r));

        List<ClaimVerdictResponse> claimResponses = view.claims().stream()
                .map(claim -> {
                    ClaimScoreResult result = resultsByClaimId.get(claim.id().toString());
                    return result == null ? null : ClaimVerdictResponse.from(claim, result);
                })
                .filter(java.util.Objects::nonNull)
                .toList();

        return new VerificationReportResponse(
                view.request().id().toString(),
                view.request().status().name(),
                view.report() == null ? null : view.report().trustScore(),
                claimResponses,
                view.report() == null ? null : view.report().explanation(),
                view.request().completedAt() == null ? null : view.request().completedAt().toString()
        );
    }
}
