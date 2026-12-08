package com.intellidispatch.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Calls an LLM API (Gemini, OpenAI, or Groq via {@code AI_API_KEY} in {@code .env})
 * to semantically rate a message's {@code urgency} (1-5) and {@code deadlineHours}.
 * Falls back cleanly when no key is configured or the external API is unreachable.
 */
@Service
public class AiMessageAnalyzerService {

    private static final Logger log = LoggerFactory.getLogger(AiMessageAnalyzerService.class);

    public record AiRatingResult(
            int urgency,
            double deadlineHours,
            String reason,
            String provider
    ) {
    }

    private final DotEnvLoader env;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public AiMessageAnalyzerService(DotEnvLoader env, ObjectMapper objectMapper, RestClient.Builder builder) {
        this.env = env;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(Duration.ofMillis(5000));
        rf.setReadTimeout(Duration.ofMillis(12000));
        this.restClient = builder.clone().requestFactory(rf).build();
    }

    public boolean isConfigured() {
        return !env.get("AI_API_KEY").isBlank();
    }

    public String activeProvider() {
        String explicit = env.get("AI_PROVIDER", "").toLowerCase(Locale.ROOT);
        String key = env.get("AI_API_KEY");
        if (key.startsWith("AIza")) {
            return "gemini";
        }
        if (key.startsWith("gsk_")) {
            return "groq";
        }
        if (key.startsWith("sk-") && explicit.isBlank()) {
            return "openai";
        }
        return explicit.isBlank() ? "gemini" : explicit;
    }

    public String activeModel() {
        String model = env.get("AI_MODEL");
        if (!model.isBlank()) {
            return model;
        }
        return switch (activeProvider()) {
            case "openai" -> "gpt-4o-mini";
            case "groq" -> "llama-3.1-8b-instant";
            default -> "gemini-2.5-flash";
        };
    }

    public Optional<AiRatingResult> analyze(String platform, String sender, String senderType, String message) {
        String apiKey = env.get("AI_API_KEY");
        if (apiKey.isBlank() || message == null || message.isBlank()) {
            return Optional.empty();
        }
        String provider = activeProvider();
        String model = activeModel();
        String prompt = """
                You rate incoming notification messages for a priority inbox.
                Analyze the message below and return ONLY valid JSON with keys:
                {"urgency": <integer 1 to 5>, "deadlineHours": <number 0.25 to 72>, "reason": "<short max 10 words>"}
                Scale:
                - urgency 5: emergency, immediate danger, critical deadline <= 1h, system outage
                - urgency 4: important academic/work deadline today, exam, interview, urgent reply
                - urgency 3: normal request, standard follow-up within 12-24h
                - urgency 2: casual conversation, non-urgent update
                - urgency 1: spam, promo, meme, social noise
                Platform: %s
                Sender: %s (%s)
                Message: %s
                """.formatted(platform, sender, senderType, message);

        try {
            String rawText = switch (provider) {
                case "openai" -> callOpenAiCompatible("https://api.openai.com/v1/chat/completions", apiKey, model, prompt);
                case "groq" -> callOpenAiCompatible("https://api.groq.com/openai/v1/chat/completions", apiKey, model, prompt);
                default -> callGemini(apiKey, model, prompt);
            };
            return parseAiJson(rawText, provider);
        } catch (Exception ex) {
            log.warn("AI rating call ({}) failed; falling back to rules: {}", provider, ex.getMessage());
            return Optional.empty();
        }
    }

    private String callGemini(String apiKey, String model, String prompt) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent?key=" + apiKey;
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "temperature", 0.1,
                        "responseMimeType", "application/json",
                        "thinkingConfig", Map.of("thinkingBudget", 0)
                )
        );
        String rawResponse = restClient.post()
                .uri(url)
                .header("Accept", "application/json")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);
        if (rawResponse == null || rawResponse.isBlank()) {
            return "";
        }
        JsonNode root = objectMapper.readTree(rawResponse);
        return root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
    }

    private String callOpenAiCompatible(String url, String apiKey, String model, String prompt) throws Exception {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.1,
                "messages", List.of(Map.of("role", "user", "content", prompt))
        );
        String rawResponse = restClient.post()
                .uri(url)
                .header("Authorization", "Bearer " + apiKey)
                .header("Accept", "application/json")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);
        if (rawResponse == null || rawResponse.isBlank()) {
            return "";
        }
        JsonNode root = objectMapper.readTree(rawResponse);
        return root.path("choices").path(0).path("message").path("content").asText("");
    }

    private Optional<AiRatingResult> parseAiJson(String rawText, String provider) {
        if (rawText == null || rawText.isBlank()) {
            return Optional.empty();
        }
        String cleaned = rawText.trim();
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1);
        }
        try {
            JsonNode json = objectMapper.readTree(cleaned);
            int urgency = Math.max(1, Math.min(5, json.path("urgency").asInt(3)));
            double deadline = Math.max(0.25, Math.min(72.0, json.path("deadlineHours").asDouble(24.0)));
            String reason = json.path("reason").asText("AI rated urgency " + urgency + "/5").trim();
            return Optional.of(new AiRatingResult(urgency, deadline, reason, provider));
        } catch (Exception ex) {
            log.debug("Could not parse AI JSON response: {}", rawText);
            return Optional.empty();
        }
    }
}
