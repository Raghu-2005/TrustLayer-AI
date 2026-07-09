package com.atvp.verification.application.query;

import com.atvp.verification.domain.Claim;
import com.atvp.verification.domain.VerificationReport;
import com.atvp.verification.domain.VerificationRequest;

import java.util.List;

public record VerificationView(VerificationRequest request, List<Claim> claims, VerificationReport report) {
}
