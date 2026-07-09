package com.atvp.ai.infrastructure.provider;

import com.atvp.ai.application.dto.ClaimDraft;
import com.atvp.ai.application.dto.StanceJudgement;
import com.atvp.ai.application.port.AiProviderPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Calls Anthropic's Messages API directly (no SDK dependency). Anthropic
 * doesn't have a strict "JSON mode" flag like OpenAI's response_format, so
 * the prompt itself is the sole enforcement of the JSON contract — the
 * templates in resources/prompts are explicit about "STRICT JSON only, no
 * markdown fences" and ModelResponseParser defensively strips fences
 * anyway in case a model wraps the output despite instructions.
 */
@Component
public class AnthropicAdapter implements AiProviderPort {

    private final RestClient restClient;
    private final PromptTemplateLoader promptLoader;
    private final ModelResponseParser parser;
    private final String model;

    public AnthropicAdapter(@Value("${atvp.ai.anthropic.api-key:}") String apiKey,
                             @Value("${atvp.ai.anthropic.base-url:https://api.anthropic.com/v1}") String baseUrl,
                             @Value("${atvp.ai.anthropic.model:claude-sonnet-4-5}") String model,
                             @Value("${atvp.ai.anthropic.version:2023-06-01}") String anthropicVersion,
                             PromptTemplateLoader promptLoader,
                             ModelResponseParser parser) {
        this.model = model;
        this.promptLoader = promptLoader;
        this.parser = parser;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("x-api-key", apiKey)
                .defaultHeader("anthropic-version", anthropicVersion)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public String providerName() {
        return "anthropic";
    }

    @Override
    public List<ClaimDraft> extractClaims(String responseText) {
        String prompt = promptLoader.render("claim-extraction.v1.txt", Map.of("TEXT", responseText));
        String content = createMessage(prompt);
        return parser.parseClaims(content);
    }

    @Override
    public List<StanceJudgement> judge(String claimText, List<String> evidencePassages) {
        String evidenceList = formatEvidenceList(evidencePassages);
        String prompt = promptLoader.render("judge.v1.txt", Map.of("CLAIM", claimText, "EVIDENCE_LIST", evidenceList));
        String content = createMessage(prompt);
        return parser.parseJudgements(content, evidencePassages.size());
    }

    private String formatEvidenceList(List<String> passages) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < passages.size(); i++) {
            sb.append(i + 1).append(". ").append(passages.get(i)).append("\n");
        }
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private String createMessage(String prompt) {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "max_tokens", 2048,
                "temperature", 0.0,
                "messages", List.of(Map.of("role", "user", "content", prompt))
        );

        Map<String, Object> response = restClient.post()
                .uri("/messages")
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            throw new IllegalStateException("Anthropic returned an empty response");
        }
        var content = (List<Map<String, Object>>) response.get("content");
        if (content == null || content.isEmpty()) {
            throw new IllegalStateException("Anthropic response contained no content blocks");
        }
        return (String) content.get(0).get("text");
    }
}
