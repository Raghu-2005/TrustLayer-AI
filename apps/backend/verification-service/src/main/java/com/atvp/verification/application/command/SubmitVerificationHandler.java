package com.atvp.verification.application.command;

import com.atvp.verification.application.port.VerificationRequestRepository;
import com.atvp.verification.domain.VerificationRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * Returns immediately after persisting the request (HTTP 202, per the
 * verification-service OpenAPI contract) — the actual pipeline runs
 * asynchronously via VerificationOrchestrator so a slow evidence source or
 * AI provider never blocks the submitting HTTP request (SRS FR-8/FR-16).
 *
 * The orchestrator is NOT invoked directly here: doing so from inside this
 * same @Transactional method would race the async worker thread against
 * this transaction's commit (the worker could start on a separate DB
 * connection before the insert is visible). Instead we publish an event
 * that VerificationSubmittedEventListener picks up strictly after commit.
 */
@Service
public class SubmitVerificationHandler {

    private final VerificationRequestRepository requestRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public SubmitVerificationHandler(VerificationRequestRepository requestRepository,
                                      ApplicationEventPublisher eventPublisher,
                                      Clock clock) {
        this.requestRepository = requestRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public VerificationRequest handle(SubmitVerificationCommand command) {
        VerificationRequest request = VerificationRequest.submit(
                command.ownerId(), command.orgId(), command.text(), command.sourceModel(), Instant.now(clock));
        VerificationRequest saved = requestRepository.save(request);
        eventPublisher.publishEvent(new VerificationSubmittedEvent(saved.id()));
        return saved;
    }
}

