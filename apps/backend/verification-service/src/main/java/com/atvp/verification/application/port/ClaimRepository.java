package com.atvp.verification.application.port;

import com.atvp.verification.domain.Claim;

import java.util.List;
import java.util.UUID;

public interface ClaimRepository {
    List<Claim> saveAll(List<Claim> claims);
    List<Claim> findByRequestId(UUID requestId);
}
