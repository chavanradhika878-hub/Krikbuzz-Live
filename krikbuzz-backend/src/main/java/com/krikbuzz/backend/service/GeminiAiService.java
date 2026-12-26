package com.krikbuzz.backend.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class GeminiAiService {
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String apiKey;
    private final String model;

    public GeminiAiService(
            ObjectMapper objectMapper,
            @Value("${ai.api-key:}") String apiKey,
            @Value("${ai.model:gemini-2.0-flash}") String model) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    }

    public String generateCommentary(String factPrompt) {
        if (apiKey == null || apiKey.isBlank()) {
            return null;
        }
        String prompt = "Write one short cricket commentary sentence using only these verified facts: "
            + factPrompt
            + " Do not invent statistics, player names, or match events.";
        return call(prompt);
    }

    public boolean isExplicitlyAbusive(String text) {
        if (apiKey == null || apiKey.isBlank()) {
            return false;
        }
        String prompt = "Moderate this fan message. Reply with exactly ABUSIVE or SAFE. "
            + "ABUSIVE means threats, hate, sexual abuse, harassment, or severe profanity. "
            + "Message: " + text.replace("\"", "'");
        String result = call(prompt);
        return result != null && result.strip().equalsIgnoreCase("ABUSIVE");
    }

    public String explainVerifiedFacts(String question, String facts) {
        if (apiKey == null || apiKey.isBlank()) {
            return facts;
        }
        String prompt = "Answer the question using only this verified database fact block. "
            + "Do not add any score, player, team, overs, rate, or target not present below. "
            + "If the fact block does not support the question, refuse briefly. "
            + "Question: " + question + "\nFacts: " + facts;
        String result = call(prompt);
        if (result == null) {
            return facts;
        }
        return result;
    }

    private String call(String prompt) {
        try {
            JsonNode body = objectMapper.createObjectNode()
                .putArray("contents")
                .addObject()
                .putArray("parts")
                .addObject()
                .put("text", prompt);

            URI uri = URI.create(
                "https://generativelanguage.googleapis.com/v1beta/models/"
                + model
                + ":generateContent?key="
                + apiKey);

            HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();

            HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                return null;
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode text = root.path("candidates").path(0).path("content")
                .path("parts").path(0).path("text");
            return text.isMissingNode() ? null : text.textValue();
        } catch (Exception exception) {
            return null;
        }
    }
}
