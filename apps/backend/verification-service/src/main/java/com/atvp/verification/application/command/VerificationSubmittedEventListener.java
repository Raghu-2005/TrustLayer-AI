package com.atvp.verification.application.command;

import com.atvp.verification.application.orchestration.VerificationOrchestrator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class VerificationSubmittedEventListener {

    private final VerificationOrchestrator orchestrator;

    public VerificationSubmittedEventListener(VerificationOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVerificationSubmitted(VerificationSubmittedEvent event) {
        orchestrator.runAsync(event.requestId());
    }
}
