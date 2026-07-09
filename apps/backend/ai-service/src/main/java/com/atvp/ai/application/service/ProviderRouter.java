package com.atvp.ai.application.service;

import com.atvp.ai.application.dto.ClaimDraft;
import com.atvp.ai.application.dto.StanceJudgement;
import com.atvp.ai.application.port.AiProviderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Selects the configured primary provider and automatically falls back to
 * the next configured provider if the primary throws (rate limit, outage,
 * auth failure, etc.) — HLD.md "AI Service ... provider abstraction for
 * OpenAI/Anthropic/... Use provider abstraction so new providers can be
 * added without changing business logic." Adding a new provider is: write
 * an AiProviderPort implementation, inject it here, add its name to
 * atvp.ai.fallback-chain — nothing else changes.
 *
 * Deliberately does NOT implement AiProviderPort itself: it injects
 * List&lt;AiProviderPort&gt; to discover every registered adapter, and if this
 * class were itself an AiProviderPort bean, Spring would include it in
 * that very list — a circular self-reference. The interfaces.rest
 * controller depends on ProviderRouter directly (its own concrete type),
 * not on AiProviderPort.
 */
@Service
public class ProviderRouter {

    private static final Logger log = LoggerFactory.getLogger(ProviderRouter.class);

    private final Map<String, AiProviderPort> providersByName;
    private final List<String> fallbackChain;

    public ProviderRouter(List<AiProviderPort> providers,
                           @Value("${atvp.ai.fallback-chain:openai,anthropic}") List<String> fallbackChain) {
        this.providersByName = providers.stream()
                .collect(java.util.stream.Collectors.toMap(AiProviderPort::providerName, p -> p));
        this.fallbackChain = fallbackChain;
    }

    public List<ClaimDraft> extractClaims(String responseText) {
        return callWithFallback(provider -> provider.extractClaims(responseText));
    }

    public List<StanceJudgement> judge(String claimText, List<String> evidencePassages) {
        return callWithFallback(provider -> provider.judge(claimText, evidencePassages));
    }

    private <T> T callWithFallback(Function<AiProviderPort, T> call) {
        RuntimeException lastError = null;
        for (String providerName : fallbackChain) {
            AiProviderPort provider = providersByName.get(providerName);
            if (provider == null) {
                log.warn("Configured fallback provider [{}] has no registered adapter, skipping", providerName);
                continue;
            }
            try {
                return call.apply(provider);
            } catch (RuntimeException e) {
                log.warn("Provider [{}] failed, trying next in fallback chain: {}", providerName, e.getMessage());
                lastError = e;
            }
        }
        throw new IllegalStateException("All configured AI providers failed", lastError);
    }
}

