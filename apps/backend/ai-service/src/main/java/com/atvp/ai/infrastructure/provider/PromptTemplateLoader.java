package com.atvp.ai.infrastructure.provider;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads versioned prompt templates from classpath:/prompts/ (LLD.md:
 * "Prompts are versioned templates ... never string-concatenated ad hoc").
 * Templates are cached after first load since they never change at
 * runtime; only a new deployment (new template file, new version suffix)
 * changes them.
 */
@Component
public class PromptTemplateLoader {

    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public String render(String templateName, Map<String, String> placeholders) {
        String template = cache.computeIfAbsent(templateName, this::load);
        String result = template;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return result;
    }

    private String load(String templateName) {
        try {
            ClassPathResource resource = new ClassPathResource("prompts/" + templateName);
            byte[] bytes = resource.getInputStream().readAllBytes();
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load prompt template: " + templateName, e);
        }
    }
}
