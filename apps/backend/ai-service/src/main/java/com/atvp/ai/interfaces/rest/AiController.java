package com.atvp.ai.interfaces.rest;

import com.atvp.ai.application.service.ProviderRouter;
import com.atvp.ai.interfaces.rest.dto.ClaimDraftResponse;
import com.atvp.ai.interfaces.rest.dto.ExtractClaimsRequest;
import com.atvp.ai.interfaces.rest.dto.ExtractClaimsResponse;
import com.atvp.ai.interfaces.rest.dto.JudgeRequest;
import com.atvp.ai.interfaces.rest.dto.JudgeResponse;
import com.atvp.ai.interfaces.rest.dto.StanceJudgementResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal-only endpoints (see InternalApiKeyFilter) called exclusively by
 * verification-service's AiServiceClient. Never exposed through the API
 * Gateway to end users.
 */
@RestController
@RequestMapping("/internal/v1/ai")
public class AiController {

    private final ProviderRouter providerRouter;

    public AiController(ProviderRouter providerRouter) {
        this.providerRouter = providerRouter;
    }

    @PostMapping("/extract-claims")
    public ExtractClaimsResponse extractClaims(@Valid @RequestBody ExtractClaimsRequest request) {
        var claims = providerRouter.extractClaims(request.text()).stream()
                .map(ClaimDraftResponse::from)
                .toList();
        return new ExtractClaimsResponse(claims);
    }

    @PostMapping("/judge")
    public JudgeResponse judge(@Valid @RequestBody JudgeRequest request) {
        var judgements = providerRouter.judge(request.claimText(), request.evidencePassages()).stream()
                .map(StanceJudgementResponse::from)
                .toList();
        return new JudgeResponse(judgements);
    }
}
