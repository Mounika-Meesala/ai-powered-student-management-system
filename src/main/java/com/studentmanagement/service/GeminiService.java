package com.studentmanagement.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.studentmanagement.dto.AiChatRequest.ChatTurn;

@Service
public class GeminiService {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public GeminiService(
            @Value("${gemini.api.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${gemini.api.key:}") String apiKey,
            @Value("${gemini.model:gemini-3.5-flash-lite}") String model) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model != null && !model.isBlank() ? model.trim() : "gemini-3.5-flash-lite";
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    public String getModel() {
        return model;
    }

    public String generateContent(String systemPrompt, List<ChatTurn> history, String userPrompt) {
        if (!isConfigured()) {
            throw new IllegalStateException(
                    "Gemini API key is not configured. Set GEMINI_API_KEY to enable AI responses.");
        }

        List<Content> contents = new ArrayList<>();
        if (history != null) {
            int start = Math.max(0, history.size() - 8);
            for (int i = start; i < history.size(); i++) {
                ChatTurn turn = history.get(i);
                if (turn != null && turn.text() != null && !turn.text().isBlank()) {
                    String role = "model".equalsIgnoreCase(turn.role()) ? "model" : "user";
                    contents.add(new Content(role, List.of(new Part(turn.text().trim()))));
                }
            }
        }
        contents.add(new Content("user", List.of(new Part(userPrompt))));

        Content systemInstruction = systemPrompt != null && !systemPrompt.isBlank()
                ? new Content(null, List.of(new Part(systemPrompt)))
                : null;

        GenerateContentRequest request = new GenerateContentRequest(
                systemInstruction,
                contents,
                new GenerationConfig(0.5, 1024)
        );

        try {
            GenerateContentResponse response = restClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/models/{model}:generateContent")
                            .queryParam("key", apiKey)
                            .build(model))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(GenerateContentResponse.class);

            if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
                throw new IllegalStateException("Gemini returned an empty response.");
            }

            Candidate first = response.candidates().get(0);
            if (first.content() == null || first.content().parts() == null || first.content().parts().isEmpty()) {
                throw new IllegalStateException("Gemini response contained no text parts.");
            }

            String text = first.content().parts().get(0).text();
            return text != null ? text.trim() : "";
        } catch (RestClientException ex) {
            throw new IllegalStateException("Failed to reach Gemini API: " + ex.getMessage(), ex);
        }
    }

    record GenerateContentRequest(
            Content systemInstruction,
            List<Content> contents,
            GenerationConfig generationConfig
    ) {}

    record Content(String role, List<Part> parts) {}

    record Part(String text) {}

    record GenerationConfig(double temperature, int maxOutputTokens) {}

    record GenerateContentResponse(List<Candidate> candidates) {}

    record Candidate(Content content) {}
}
