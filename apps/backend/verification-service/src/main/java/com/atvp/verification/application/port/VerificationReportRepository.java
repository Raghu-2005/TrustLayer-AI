package com.atvp.verification.application.port;

import com.atvp.verification.domain.VerificationReport;

import java.util.Optional;
import java.util.UUID;

public interface VerificationReportRepository {
    VerificationReport save(VerificationReport report);
    Optional<VerificationReport> findByRequestId(UUID requestId);
}
