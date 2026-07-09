package com.atvp.verification.application.port;

import com.atvp.verification.domain.VerificationRequest;

import java.util.Optional;
import java.util.UUID;

public interface VerificationRequestRepository {
    VerificationRequest save(VerificationRequest request);
    Optional<VerificationRequest> findById(UUID id);
}
