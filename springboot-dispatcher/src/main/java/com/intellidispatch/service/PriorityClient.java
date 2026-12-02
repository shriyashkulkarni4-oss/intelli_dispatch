package com.intellidispatch.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.intellidispatch.model.Notification;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Stage 4 HTTP client for {@code python-priority-service} ({@code :5001}).
 *
 * <p>Calls {@code POST /predict}, {@code POST /predict/batch}, and {@code GET /health}.
 * Falls back cleanly to a deterministic scoring formula if the Python ML service is offline.
 */
@Service
public class PriorityClient {

    private static final Logger log = LoggerFactory.getLogger(PriorityClient.class);

    private final RestClient restClient;
    private final boolean fallbackEnabled;

    public record PriorityResult(double score, boolean fallbackUsed) {
    }

    public record BatchPriorityResult(List<Double> scores, boolean fallbackUsed) {
    }

    @Autowired
    public PriorityClient(
            RestClient.Builder restClientBuilder,
            @Value("${intellidispatch.priority-service.url:http://localhost:5001}") String baseUrl,
            @Value("${intellidispatch.priority-service.timeout-ms:2000}") int timeoutMs,
            @Value("${intellidispatch.priority-service.fallback-enabled:true}") boolean fallbackEnabled) {
        this(configureBuilder(restClientBuilder, timeoutMs), baseUrl, fallbackEnabled);
    }

    /**
     * Package-private constructor for unit tests with {@code MockRestServiceServer},
     * avoiding overwriting the mock request factory on {@link RestClient.Builder}.
     */
    PriorityClient(RestClient.Builder restClientBuilder, String baseUrl, boolean fallbackEnabled) {
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .build();
        this.fallbackEnabled = fallbackEnabled;
    }

    private static RestClient.Builder configureBuilder(RestClient.Builder builder, int timeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));
        return builder.requestFactory(requestFactory);
    }

    public boolean isHealthy() {
        try {
            JsonNode response = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                return false;
            }
            String status = response.path("status").asText("");
            return "ok".equalsIgnoreCase(status) || "healthy".equalsIgnoreCase(status) || response.path("ok").asBoolean(false);
        } catch (Exception ex) {
            log.debug("Priority service health check failed: {}", ex.getMessage());
            return false;
        }
    }

    public PriorityResult predict(Notification notification) {
        try {
            Map<String, Object> payload = toFeaturePayload(notification);
            JsonNode response = restClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);
            double score = extractSingleScore(response);
            return new PriorityResult(clampScore(score), false);
        } catch (Exception ex) {
            if (!fallbackEnabled) {
                throw new IllegalStateException("Priority service unavailable for notification " + notification.getId(), ex);
            }
            log.warn("Priority service unreachable for notification id={}; using deterministic fallback ({})",
                    notification.getId(), ex.getClass().getSimpleName());
            return new PriorityResult(calculateFallbackScore(notification), true);
        }
    }

    public BatchPriorityResult predictBatch(List<Notification> notifications) {
        if (notifications.isEmpty()) {
            return new BatchPriorityResult(List.of(), false);
        }
        try {
            List<Map<String, Object>> items = new ArrayList<>(notifications.size());
            for (Notification n : notifications) {
                items.add(toFeaturePayload(n));
            }
            Map<String, Object> body = Map.of("notifications", items);
            JsonNode response = restClient.post()
                    .uri("/predict/batch")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            List<Double> scores = extractBatchScores(response, notifications.size());
            return new BatchPriorityResult(scores, false);
        } catch (Exception ex) {
            if (!fallbackEnabled) {
                throw new IllegalStateException("Priority service batch call failed", ex);
            }
            log.warn("Priority service batch unreachable for count={}; using deterministic fallback ({})",
                    notifications.size(), ex.getClass().getSimpleName());
            List<Double> fallbackScores = new ArrayList<>(notifications.size());
            for (Notification n : notifications) {
                fallbackScores.add(calculateFallbackScore(n));
            }
            return new BatchPriorityResult(fallbackScores, true);
        }
    }

    /**
     * Deterministic fallback formula (0-100):
     * 35% urgency (1-5) + 35% baseImportance (1-5) + 30% deadline proximity.
     */
    public static double calculateFallbackScore(Notification notification) {
        double urgencyPts = (Math.max(1, Math.min(5, notification.getUrgency())) / 5.0) * 35.0;
        double importancePts = (Math.max(1, Math.min(5, notification.getBaseImportance())) / 5.0) * 35.0;
        double dl = Math.max(0.0, notification.getDeadlineHours());
        double deadlinePts;
        if (dl <= 1.0) {
            deadlinePts = 30.0;
        } else if (dl <= 4.0) {
            deadlinePts = 26.0;
        } else if (dl <= 12.0) {
            deadlinePts = 20.0;
        } else if (dl <= 24.0) {
            deadlinePts = 14.0;
        } else if (dl <= 48.0) {
            deadlinePts = 8.0;
        } else {
            deadlinePts = 4.0;
        }
        return clampScore(Math.round((urgencyPts + importancePts + deadlinePts) * 100.0) / 100.0);
    }

    private static Map<String, Object> toFeaturePayload(Notification n) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("source", n.getSourceType());
        payload.put("sender_type", n.getSenderType());
        payload.put("category", n.getCategory());
        payload.put("urgency", n.getUrgency());
        payload.put("base_importance", n.getBaseImportance());
        payload.put("deadline_hours", n.getDeadlineHours());
        return payload;
    }

    private static double extractSingleScore(JsonNode node) {
        if (node == null) {
            throw new IllegalStateException("Empty response from priority service");
        }
        if (node.has("priority_score")) {
            return node.get("priority_score").asDouble();
        }
        if (node.has("priorityScore")) {
            return node.get("priorityScore").asDouble();
        }
        throw new IllegalStateException("Missing priority_score field in response");
    }

    private static List<Double> extractBatchScores(JsonNode response, int expectedSize) {
        if (response == null) {
            throw new IllegalStateException("Empty batch response from priority service");
        }
        JsonNode arrayNode = response;
        if (response.isObject()) {
            if (response.has("predictions")) {
                arrayNode = response.get("predictions");
            } else if (response.has("scores")) {
                arrayNode = response.get("scores");
            } else if (response.has("results")) {
                arrayNode = response.get("results");
            }
        }
        if (!arrayNode.isArray() || arrayNode.size() != expectedSize) {
            throw new IllegalStateException("Unexpected batch prediction shape or count");
        }
        List<Double> scores = new ArrayList<>(expectedSize);
        for (JsonNode item : arrayNode) {
            if (item.isNumber()) {
                scores.add(clampScore(item.asDouble()));
            } else {
                scores.add(clampScore(extractSingleScore(item)));
            }
        }
        return scores;
    }

    private static double clampScore(double score) {
        return Math.max(0.0, Math.min(100.0, score));
    }
}
