package com.atvp.verification.application.port;

public record StanceJudgement(String stance, String reasoning) {
    // stance is one of "SUPPORTS" | "CONTRADICTS" | "NEUTRAL" — kept as a
    // plain String at the port boundary rather than importing the scoring
    // package's Stance enum, so the AI-service client stays decoupled from
    // verification-service's internal scoring types; the orchestrator maps
    // between them explicitly (see VerificationOrchestrator).
}
