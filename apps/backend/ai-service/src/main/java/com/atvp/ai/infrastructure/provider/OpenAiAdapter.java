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
 * Calls OpenAI's Chat Completions API directly (no SDK dependency, just
 * REST — see docs/api-contracts and HLD.md "AI PIPELINE"). Uses
 * response_format=json_object so the model is constrained to emit valid
 * JSON matching the prompt's documented schema (see resources/prompts).
 */
@Component
public class OpenAiAdapter implements AiProviderPort {

    private final RestClient restClient;
    private final PromptTemplateLoader promptLoader;
    private final ModelResponseParser parser;
    private final String model;

    public OpenAiAdapter(@Value("${atvp.ai.openai.api-key:}") String apiKey,
                          @Value("${atvp.ai.openai.base-url:https://api.openai.com/v1}") String baseUrl,
                          @Value("${atvp.ai.openai.model:gpt-4o-mini}") String model,
                          PromptTemplateLoader promptLoader,
                          ModelResponseParser parser) {
        this.model = model;
        this.promptLoader = promptLoader;
        this.parser = parser;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public String providerName() {
        return "openai";
    }

    @Override
    public List<ClaimDraft> extractClaims(String responseText) {
        String prompt = promptLoader.render("claim-extraction.v1.txt", Map.of("TEXT", responseText));
        String content = chatCompletion(prompt);
        return parser.parseClaims(content);
    }

    @Override
    public List<StanceJudgement> judge(String claimText, List<String> evidencePassages) {
        String evidenceList = formatEvidenceList(evidencePassages);
        String prompt = promptLoader.render("judge.v1.txt", Map.of("CLAIM", claimText, "EVIDENCE_LIST", evidenceList));
        String content = chatCompletion(prompt);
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
    private String chatCompletion(String prompt) {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "response_format", Map.of("type", "json_object"),
                "temperature", 0.0
        );

        Map<String, Object> response = restClient.post()
                .uri("/chat/completions")
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            throw new IllegalStateException("OpenAI returned an empty response");
        }
        var choices = (List<Map<String, Object>>) response.get("choices");
        if (choices == null || choices.isEmpty()) {
            throw new IllegalStateException("OpenAI response contained no choices");
        }
        var message = (Map<String, Object>) choices.get(0).get("message");
        return (String) message.get("content");
    }
}
