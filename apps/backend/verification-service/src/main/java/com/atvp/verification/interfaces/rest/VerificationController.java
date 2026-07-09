package com.atvp.verification.interfaces.rest;

import com.atvp.verification.application.command.SubmitVerificationCommand;
import com.atvp.verification.application.command.SubmitVerificationHandler;
import com.atvp.verification.application.query.GetVerificationHandler;
import com.atvp.verification.infrastructure.streaming.VerificationSseSubscriber;
import com.atvp.verification.interfaces.rest.dto.SubmitVerificationRequest;
import com.atvp.verification.interfaces.rest.dto.SubmitVerificationResponse;
import com.atvp.verification.interfaces.rest.dto.VerificationReportResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/verifications")
public class VerificationController {

    private final SubmitVerificationHandler submitVerificationHandler;
    private final GetVerificationHandler getVerificationHandler;
    private final VerificationSseSubscriber sseSubscriber;

    public VerificationController(SubmitVerificationHandler submitVerificationHandler,
                                   GetVerificationHandler getVerificationHandler,
                                   VerificationSseSubscriber sseSubscriber) {
        this.submitVerificationHandler = submitVerificationHandler;
        this.getVerificationHandler = getVerificationHandler;
        this.sseSubscriber = sseSubscriber;
    }

    @PostMapping
    public ResponseEntity<SubmitVerificationResponse> submit(@AuthenticationPrincipal Jwt jwt,
                                                              @Valid @RequestBody SubmitVerificationRequest request) {
        UUID ownerId = UUID.fromString(jwt.getSubject());
        UUID orgId = request.orgId() != null && !request.orgId().isBlank() ? UUID.fromString(request.orgId()) : null;

        var command = new SubmitVerificationCommand(ownerId, orgId, request.text(), request.sourceModel());
        var saved = submitVerificationHandler.handle(command);

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(SubmitVerificationResponse.from(saved));
    }

    @GetMapping("/{id}")
    public VerificationReportResponse get(@PathVariable UUID id) {
        var view = getVerificationHandler.handle(id);
        return VerificationReportResponse.from(view);
    }

    @GetMapping(value = "/{id}/stream", produces = "text/event-stream")
    public SseEmitter stream(@PathVariable UUID id) {
        return sseSubscriber.subscribe(id);
    }
}
