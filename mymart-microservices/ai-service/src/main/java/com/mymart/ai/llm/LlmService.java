package com.mymart.ai.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mymart.ai.config.AiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Thin wrapper over free-tier LLM providers (Groq first, Gemini fallback).
 * All methods degrade gracefully: when no API key is configured the service
 * reports itself unavailable and callers fall back to non-AI behaviour.
 */
@Slf4j
@Service
public class LlmService {

    private final AiProperties properties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public LlmService(AiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder().build();
    }

    public boolean isAvailable() {
        return properties.getGroq().isConfigured() || properties.getGemini().isConfigured();
    }

    public List<String> configuredProviders() {
        List<String> providers = new ArrayList<>();
        if (properties.getGroq().isConfigured()) providers.add("groq");
        if (properties.getGemini().isConfigured()) providers.add("gemini");
        return providers;
    }

    /**
     * Single-turn chat completion. Returns empty when no provider is configured
     * or all providers fail.
     */
    public Optional<String> chat(String systemPrompt, String userPrompt) {
        if (properties.getGroq().isConfigured()) {
            Optional<String> result = chatGroq(systemPrompt, userPrompt);
            if (result.isPresent()) return result;
        }
        if (properties.getGemini().isConfigured()) {
            Optional<String> result = chatGemini(systemPrompt, userPrompt);
            if (result.isPresent()) return result;
        }
        return Optional.empty();
    }

    private Optional<String> chatGroq(String systemPrompt, String userPrompt) {
        AiProperties.Provider groq = properties.getGroq();
        try {
            ObjectNode message = objectMapper.createObjectNode();
            ArrayNode messages = objectMapper.createArrayNode();

            ObjectNode system = objectMapper.createObjectNode();
            system.put("role", "system");
            system.put("content", systemPrompt);
            messages.add(system);

            ObjectNode user = objectMapper.createObjectNode();
            user.put("role", "user");
            user.put("content", userPrompt);
            messages.add(user);

            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", groq.getModel());
            body.set("messages", messages);
            body.put("temperature", 0.4);
            body.put("max_tokens", 1024);

            String response = restClient.post()
                    .uri(groq.getBaseUrl() + "/chat/completions")
                    .header("Authorization", "Bearer " + groq.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body.toString())
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isTextual() && !content.asText().isBlank()) {
                return Optional.of(content.asText().trim());
            }
        } catch (Exception e) {
            log.warn("Groq request failed, falling back: {}", e.getMessage());
        }
        return Optional.empty();
    }

    private Optional<String> chatGemini(String systemPrompt, String userPrompt) {
        AiProperties.Provider gemini = properties.getGemini();
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("system_instruction", systemPrompt);

            ObjectNode content = objectMapper.createObjectNode();
            ArrayNode parts = objectMapper.createArrayNode();
            ObjectNode part = objectMapper.createObjectNode();
            part.put("text", userPrompt);
            parts.add(part);
            content.set("parts", parts);
            ArrayNode contents = objectMapper.createArrayNode();
            contents.add(content);
            body.set("contents", contents);

            ObjectNode generationConfig = objectMapper.createObjectNode();
            generationConfig.put("temperature", 0.4);
            generationConfig.put("maxOutputTokens", 1024);
            body.set("generationConfig", generationConfig);

            String response = restClient.post()
                    .uri(gemini.getBaseUrl() + "/models/" + gemini.getModel()
                            + ":generateContent?key=" + gemini.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body.toString())
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);
            JsonNode text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            if (text.isTextual() && !text.asText().isBlank()) {
                return Optional.of(text.asText().trim());
            }
        } catch (Exception e) {
            log.warn("Gemini request failed: {}", e.getMessage());
        }
        return Optional.empty();
    }
}
