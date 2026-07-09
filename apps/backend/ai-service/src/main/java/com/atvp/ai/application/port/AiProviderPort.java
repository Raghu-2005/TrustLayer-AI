package com.atvp.ai.application.port;

import com.atvp.ai.application.dto.ClaimDraft;
import com.atvp.ai.application.dto.StanceJudgement;

import java.util.List;

/**
 * Abstraction every LLM provider adapter implements (HLD.md "AI MODELS":
 * "Use provider abstraction so new providers can be added without changing
 * business logic"). Two adapters are implemented for real:
 * OpenAiAdapter and AnthropicAdapter. The interface is intentionally
 * provider-agnostic so Gemini/Mistral/Llama/DeepSeek/Ollama/Azure
 * OpenAI/HuggingFace adapters are pure additions later — same interface,
 * new implementation, registered in ProviderRouter — never a change to
 * verification-service or to this interface itself.
 */
public interface AiProviderPort {

    String providerName();

    List<ClaimDraft> extractClaims(String responseText);

    /** Judges each evidence passage's stance toward the claim, in the same order as evidencePassages. */
    List<StanceJudgement> judge(String claimText, List<String> evidencePassages);
}
