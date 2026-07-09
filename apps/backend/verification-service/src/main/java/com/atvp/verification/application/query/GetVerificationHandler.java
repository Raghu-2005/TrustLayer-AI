package com.atvp.verification.application.query;

import com.atvp.verification.application.port.ClaimRepository;
import com.atvp.verification.application.port.VerificationReportRepository;
import com.atvp.verification.application.port.VerificationRequestRepository;
import com.atvp.verification.domain.Claim;
import com.atvp.verification.domain.VerificationReport;
import com.atvp.verification.domain.VerificationRequest;
import com.atvp.verification.domain.exception.VerificationNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class GetVerificationHandler {

    private final VerificationRequestRepository requestRepository;
    private final ClaimRepository claimRepository;
    private final VerificationReportRepository reportRepository;

    public GetVerificationHandler(VerificationRequestRepository requestRepository,
                                   ClaimRepository claimRepository,
                                   VerificationReportRepository reportRepository) {
        this.requestRepository = requestRepository;
        this.claimRepository = claimRepository;
        this.reportRepository = reportRepository;
    }

    public VerificationView handle(UUID requestId) {
        VerificationRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new VerificationNotFoundException(requestId));
        List<Claim> claims = claimRepository.findByRequestId(requestId);
        Optional<VerificationReport> report = reportRepository.findByRequestId(requestId);
        return new VerificationView(request, claims, report.orElse(null));
    }
}
