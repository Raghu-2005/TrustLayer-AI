package com.atvp.ai.infrastructure.provider;

import com.atvp.ai.application.dto.ClaimDraft;
import com.atvp.ai.application.dto.StanceJudgement;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses the strict-JSON model output described in the prompt templates
 * into domain DTOs. Centralized here so both adapters (and any future
 * provider) share identical, defensively-coded parsing rather than each
 * adapter re-implementing JSON extraction slightly differently.
 */
@Component
public class ModelResponseParser {

    private final ObjectMapper objectMapper;

    public ModelResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<ClaimDraft> parseClaims(String modelOutput) {
        try {
            JsonNode root = objectMapper.readTree(stripCodeFences(modelOutput));
            JsonNode claims = root.path("claims");
            List<ClaimDraft> result = new ArrayList<>();
            if (claims.isArray()) {
                for (JsonNode claim : claims) {
                    String text = claim.path("text").asText(null);
                    if (text == null || text.isBlank()) {
                        continue;
                    }
                    String category = claim.path("category").asText("general");
                    double weight = claim.path("certaintyWeight").asDouble(1.0);
                    result.add(new ClaimDraft(text, category, weight <= 0 ? 1.0 : weight));
                }
            }
            return result;
        } catch (Exception e) {
            throw new ModelResponseParseException("Failed to parse claim extraction response as JSON", e);
        }
    }

    public List<StanceJudgement> parseJudgements(String modelOutput, int expectedCount) {
        try {
            JsonNode root = objectMapper.readTree(stripCodeFences(modelOutput));
            JsonNode judgements = root.path("judgements");
            List<StanceJudgement> result = new ArrayList<>();
            if (judgements.isArray()) {
                for (JsonNode j : judgements) {
                    String stance = j.path("stance").asText("NEUTRAL");
                    String reasoning = j.path("reasoning").asText("");
                    result.add(new StanceJudgement(normalizeStance(stance), reasoning));
                }
            }
            // Defensive: if the model returned fewer judgements than evidence passages,
            // pad with NEUTRAL rather than letting index misalignment corrupt scoring.
            while (result.size() < expectedCount) {
                result.add(new StanceJudgement("NEUTRAL", "model did not return a judgement for this passage"));
            }
            return result;
        } catch (Exception e) {
            throw new ModelResponseParseException("Failed to parse judge response as JSON", e);
        }
    }

    private String normalizeStance(String raw) {
        String upper = raw == null ? "" : raw.toUpperCase().trim();
        return switch (upper) {
            case "SUPPORTS", "CONTRADICTS", "NEUTRAL" -> upper;
            default -> "NEUTRAL";
        };
    }

    /** Some models wrap JSON in ```json fences despite instructions not to; strip defensively. */
    private String stripCodeFences(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline != -1 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }
}
