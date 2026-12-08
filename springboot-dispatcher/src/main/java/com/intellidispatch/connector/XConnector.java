package com.intellidispatch.connector;

import com.fasterxml.jackson.databind.JsonNode;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.service.NotificationIngestionService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Optional official X (Twitter) API v2 mentions polling connector using {@code X_BEARER_TOKEN}
 * and {@code X_USER_ID}, with rate-limit backoff handling.
 */
@Component
public class XConnector implements SourceConnector {

    private static final Logger log = LoggerFactory.getLogger(XConnector.class);
    private static final String X_API_BASE = "https://api.twitter.com";

    private final ConnectorProperties properties;
    private final NotificationIngestionService ingestionService;
    private final RestClient restClient;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicReference<String> sinceId = new AtomicReference<>();
    private final AtomicLong backoffUntilEpochMs = new AtomicLong(0);
    private final AtomicLong consecutiveRateLimits = new AtomicLong(0);
    private ScheduledExecutorService poller;

    @Autowired
    public XConnector(
            ConnectorProperties properties,
            NotificationIngestionService ingestionService,
            RestClient.Builder restClientBuilder) {
        this(properties, ingestionService, restClientBuilder, X_API_BASE);
    }

    XConnector(
            ConnectorProperties properties,
            NotificationIngestionService ingestionService,
            RestClient.Builder restClientBuilder,
            String apiBaseUrl) {
        this.properties = properties;
        this.ingestionService = ingestionService;
        this.restClient = restClientBuilder.baseUrl(apiBaseUrl).build();
    }

    @Override
    public String platform() {
        return "x";
    }

    @Override
    public void start() {
        ConnectorProperties.XConfig cfg = properties.getX();
        if (!cfg.isEnabled()) {
            log.info("XConnector disabled by config (optional connector)");
            return;
        }
        if (!running.compareAndSet(false, true)) {
            return;
        }
        if (!cfg.isLiveMode()) {
            log.info("XConnector started in simulator mode");
            return;
        }
        if (isBlank(cfg.getBearerToken()) || isBlank(cfg.getUserId())) {
            log.warn("XConnector configured for live mode but X_BEARER_TOKEN / X_USER_ID missing; staying idle");
            running.set(false);
            return;
        }
        poller = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "x-mentions-poller");
            t.setDaemon(true);
            return t;
        });
        long intervalMs = Math.max(15000L, cfg.getPollIntervalMs());
        poller.scheduleWithFixedDelay(this::pollOnceSafe, 2000, intervalMs, TimeUnit.MILLISECONDS);
        log.info("XConnector started in live API v2 mentions polling mode");
    }

    @Override
    public void stop() {
        running.set(false);
        if (poller != null) {
            poller.shutdownNow();
            poller = null;
        }
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    public void pollOnceSafe() {
        if (!running.get()) {
            return;
        }
        if (System.currentTimeMillis() < backoffUntilEpochMs.get()) {
            return;
        }
        try {
            pollOnce();
        } catch (Exception ex) {
            log.warn("X mentions poll failed: {}", ex.getClass().getSimpleName());
        }
    }

    public List<NotificationResponse> pollOnce() {
        if (System.currentTimeMillis() < backoffUntilEpochMs.get()) {
            return List.of();
        }
        ConnectorProperties.XConfig cfg = properties.getX();
        if (isBlank(cfg.getBearerToken()) || isBlank(cfg.getUserId())) {
            return List.of();
        }
        try {
            String since = sinceId.get();
            JsonNode root = restClient.get()
                    .uri(uriBuilder -> {
                        var b = uriBuilder
                                .path("/2/users/{userId}/mentions")
                                .queryParam("tweet.fields", "created_at,author_id");
                        if (!isBlank(since)) {
                            b.queryParam("since_id", since);
                        }
                        return b.build(cfg.getUserId());
                    })
                    .header("Authorization", "Bearer " + cfg.getBearerToken())
                    .retrieve()
                    .body(JsonNode.class);

            consecutiveRateLimits.set(0);
            if (root == null) {
                return List.of();
            }
            String newestId = root.path("meta").path("newest_id").asText("");
            if (!newestId.isBlank()) {
                sinceId.set(newestId);
            }
            List<NotificationRequest> batch = new ArrayList<>();
            for (JsonNode tweet : root.path("data")) {
                NotificationRequest mapped = mapMention(tweet, cfg.getUserId());
                if (mapped != null) {
                    batch.add(mapped);
                }
            }
            return batch.isEmpty() ? List.of() : ingestionService.ingestBulk(batch).notifications();
        } catch (HttpClientErrorException.TooManyRequests ex) {
            applyRateLimitBackoff(ex);
            return List.of();
        }
    }

    public NotificationRequest mapMention(JsonNode tweet, String targetUserId) {
        if (tweet == null || tweet.isMissingNode()) {
            return null;
        }
        String id = tweet.path("id").asText("");
        String text = tweet.path("text").asText("");
        if (id.isBlank() || text.isBlank()) {
            return null;
        }
        String authorId = tweet.path("author_id").asText("x-user");
        Instant createdAt = Instant.now();
        String createdAtStr = tweet.path("created_at").asText("");
        if (!createdAtStr.isBlank()) {
            try {
                createdAt = Instant.parse(createdAtStr);
            } catch (Exception ignored) {
                // Keep Instant.now()
            }
        }
        NotificationRequest req = new NotificationRequest();
        req.setPlatform("x");
        req.setExternalId("x-" + id);
        req.setSender(authorId);
        req.setMessage(text);
        req.setSourceType("Social");
        req.setSenderType("User");
        req.setCategory("General");
        req.setChannel("x");
        req.setRecipientUser(isBlank(targetUserId) ? "default-user" : targetUserId);
        req.setCreatedAt(createdAt);
        return req;
    }

    long getBackoffUntilEpochMs() {
        return backoffUntilEpochMs.get();
    }

    private void applyRateLimitBackoff(HttpClientErrorException.TooManyRequests ex) {
        long attempt = consecutiveRateLimits.incrementAndGet();
        long now = System.currentTimeMillis();
        long backoffMs = Math.min(900_000L, 15_000L * (1L << Math.min(5, attempt - 1)));
        String resetHeader = ex.getResponseHeaders() != null
                ? ex.getResponseHeaders().getFirst("x-rate-limit-reset")
                : null;
        if (resetHeader != null && !resetHeader.isBlank()) {
            try {
                long resetEpochMs = Long.parseLong(resetHeader.trim()) * 1000L;
                if (resetEpochMs > now) {
                    backoffMs = Math.min(900_000L, resetEpochMs - now);
                }
            } catch (NumberFormatException ignored) {
                // Use exponential backoff
            }
        }
        backoffUntilEpochMs.set(now + backoffMs);
        log.warn("X API rate limit hit (429); backing off for {} ms", backoffMs);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
