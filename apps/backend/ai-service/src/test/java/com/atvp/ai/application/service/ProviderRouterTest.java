package com.atvp.ai.application.service;

import com.atvp.ai.application.dto.ClaimDraft;
import com.atvp.ai.application.dto.StanceJudgement;
import com.atvp.ai.application.port.AiProviderPort;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProviderRouterTest {

    @Test
    void usesFirstProviderInChainWhenItSucceeds() {
        var primary = new StubProvider("openai", List.of(new ClaimDraft("claim A", "general", 1.0)), null);
        var secondary = new StubProvider("anthropic", List.of(new ClaimDraft("should not be used", "general", 1.0)), null);

        var router = new ProviderRouter(List.of(primary, secondary), List.of("openai", "anthropic"));

        var result = router.extractClaims("some AI response text");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).text()).isEqualTo("claim A");
        assertThat(primary.callCount).isEqualTo(1);
        assertThat(secondary.callCount).isZero();
    }

    @Test
    void fallsBackToNextProviderWhenPrimaryThrows() {
        var primary = new StubProvider("openai", null, new RuntimeException("rate limited"));
        var secondary = new StubProvider("anthropic", List.of(new ClaimDraft("claim from fallback", "general", 1.0)), null);

        var router = new ProviderRouter(List.of(primary, secondary), List.of("openai", "anthropic"));

        var result = router.extractClaims("text");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).text()).isEqualTo("claim from fallback");
        assertThat(primary.callCount).isEqualTo(1);
        assertThat(secondary.callCount).isEqualTo(1);
    }

    @Test
    void throwsWhenEveryProviderInChainFails() {
        var primary = new StubProvider("openai", null, new RuntimeException("down"));
        var secondary = new StubProvider("anthropic", null, new RuntimeException("also down"));

        var router = new ProviderRouter(List.of(primary, secondary), List.of("openai", "anthropic"));

        assertThatThrownBy(() -> router.extractClaims("text")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void skipsUnregisteredProviderNamesInFallbackChain() {
        var onlyProvider = new StubProvider("anthropic", List.of(new ClaimDraft("x", "general", 1.0)), null);

        // "openai" is listed first but has no registered adapter -> must skip straight to anthropic
        var router = new ProviderRouter(List.of(onlyProvider), List.of("openai", "anthropic"));

        var result = router.extractClaims("text");

        assertThat(result).hasSize(1);
    }

    private static class StubProvider implements AiProviderPort {
        private final String name;
        private final List<ClaimDraft> claimsToReturn;
        private final RuntimeException toThrow;
        int callCount = 0;

        StubProvider(String name, List<ClaimDraft> claimsToReturn, RuntimeException toThrow) {
            this.name = name;
            this.claimsToReturn = claimsToReturn;
            this.toThrow = toThrow;
        }

        @Override
        public String providerName() {
            return name;
        }

        @Override
        public List<ClaimDraft> extractClaims(String responseText) {
            callCount++;
            if (toThrow != null) {
                throw toThrow;
            }
            return claimsToReturn;
        }

        @Override
        public List<StanceJudgement> judge(String claimText, List<String> evidencePassages) {
            callCount++;
            if (toThrow != null) {
                throw toThrow;
            }
            return List.of();
        }
    }
}
