package com.atvp.verification.application.port;

import java.util.List;

public interface EvidenceServicePort {
    List<EvidenceCandidate> retrieveEvidence(String claimText, String category);
}
