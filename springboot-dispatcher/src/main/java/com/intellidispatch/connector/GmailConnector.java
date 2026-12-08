package com.intellidispatch.connector;

import com.fasterxml.jackson.databind.JsonNode;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.service.NotificationIngestionService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Official Gmail API connector using OAuth 2.0 installed-app flow (read-only scope
 * {@code https://www.googleapis.com/auth/gmail.readonly}, test-user mode) and {@code historyId} polling.
 */
@Component
public class GmailConnector implements SourceConnector {

    public static final String READONLY_SCOPE = "https://www.googleapis.com/auth/gmail.readonly";
    private static final Logger log = LoggerFactory.getLogger(GmailConnector.class);
    private static final String GMAIL_API_BASE = "https://gmail.googleapis.com";
    private static final String OAUTH_TOKEN_URL = "https://oauth2.googleapis.com/token";

    private final ConnectorProperties properties;
    private final NotificationIngestionService ingestionService;
    private final RestClient gmailClient;
    private final RestClient oauthClient;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicReference<String> lastHistoryId = new AtomicReference<>();
    private ScheduledExecutorService poller;

    @Autowired
    public GmailConnector(
            ConnectorProperties properties,
            NotificationIngestionService ingestionService,
            RestClient.Builder restClientBuilder) {
        this(properties, ingestionService, restClientBuilder.clone(), restClientBuilder.clone(),
                GMAIL_API_BASE, OAUTH_TOKEN_URL);
    }

    GmailConnector(
            ConnectorProperties properties,
            NotificationIngestionService ingestionService,
            RestClient.Builder gmailBuilder,
            RestClient.Builder oauthBuilder,
            String gmailBaseUrl,
            String oauthTokenUrl) {
        this.properties = properties;
        this.ingestionService = ingestionService;
        this.gmailClient = gmailBuilder.baseUrl(gmailBaseUrl).build();
        this.oauthClient = oauthBuilder.baseUrl(oauthTokenUrl).build();
    }

    @Override
    public String platform() {
        return "gmail";
    }

    @Override
    public void start() {
        ConnectorProperties.GmailConfig cfg = properties.getGmail();
        if (!cfg.isEnabled()) {
            return;
        }
        if (!running.compareAndSet(false, true)) {
            return;
        }
        if (!cfg.isLiveMode()) {
            log.info("GmailConnector started in simulator mode");
            return;
        }
        if (isBlank(cfg.getClientId()) || isBlank(cfg.getClientSecret()) || isBlank(cfg.getRefreshToken())) {
            log.warn("GmailConnector configured for live mode but OAuth2 credentials are missing; staying idle");
            running.set(false);
            return;
        }
        poller = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "gmail-poller");
            t.setDaemon(true);
            return t;
        });
        long intervalMs = Math.max(5000L, cfg.getPollIntervalMs());
        poller.scheduleWithFixedDelay(this::pollOnceSafe, 1000, intervalMs, TimeUnit.MILLISECONDS);
        log.info("GmailConnector started in live historyId polling mode (read-only)");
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

    public static String buildInstalledAppAuthUrl(String clientId, String redirectUri) {
        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + urlEncode(clientId)
                + "&redirect_uri=" + urlEncode(redirectUri)
                + "&response_type=code"
                + "&scope=" + urlEncode(READONLY_SCOPE)
                + "&access_type=offline&prompt=consent";
    }

    public void pollOnceSafe() {
        if (!running.get()) {
            return;
        }
        try {
            pollOnce();
        } catch (Exception ex) {
            log.warn("Gmail polling cycle failed: {}", ex.getClass().getSimpleName());
        }
    }

    /**
     * Refreshes an OAuth 2.0 access token and fetches new messages since {@code lastHistoryId}.
     */
    public List<NotificationResponse> pollOnce() {
        ConnectorProperties.GmailConfig cfg = properties.getGmail();
        String accessToken = refreshAccessToken(cfg);
        if (isBlank(accessToken)) {
            return List.of();
        }

        String userId = isBlank(cfg.getUserId()) ? "me" : cfg.getUserId();
        String startHistoryId = lastHistoryId.get();
        if (isBlank(startHistoryId)) {
            JsonNode profile = gmailClient.get()
                    .uri("/gmail/v1/users/{userId}/profile", userId)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(JsonNode.class);
            if (profile != null && profile.hasNonNull("historyId")) {
                lastHistoryId.set(profile.get("historyId").asText());
            }
            return List.of();
        }

        JsonNode history = gmailClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/gmail/v1/users/{userId}/history")
                        .queryParam("startHistoryId", startHistoryId)
                        .queryParam("historyTypes", "messageAdded")
                        .build(userId))
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(JsonNode.class);
        if (history == null) {
            return List.of();
        }
        if (history.hasNonNull("historyId")) {
            lastHistoryId.set(history.get("historyId").asText());
        }

        Set<String> newMessageIds = new LinkedHashSet<>();
        for (JsonNode record : history.path("history")) {
            for (JsonNode added : record.path("messagesAdded")) {
                String msgId = added.path("message").path("id").asText("");
                if (!msgId.isBlank()) {
                    newMessageIds.add(msgId);
                }
            }
        }
        if (newMessageIds.isEmpty()) {
            return List.of();
        }

        List<NotificationRequest> batch = new ArrayList<>(newMessageIds.size());
        for (String msgId : newMessageIds) {
            JsonNode messageNode = gmailClient.get()
                    .uri("/gmail/v1/users/{userId}/messages/{id}?format=metadata&metadataHeaders=From&metadataHeaders=Subject",
                            userId, msgId)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(JsonNode.class);
            NotificationRequest mapped = mapMessage(messageNode);
            if (mapped != null) {
                batch.add(mapped);
            }
        }
        return batch.isEmpty() ? List.of() : ingestionService.ingestBulk(batch).notifications();
    }

    public NotificationRequest mapMessage(JsonNode msg) {
        if (msg == null || msg.isMissingNode()) {
            return null;
        }
        String id = msg.path("id").asText("");
        if (id.isBlank()) {
            return null;
        }
        String from = "gmail-sender";
        String subject = "";
        for (JsonNode header : msg.path("payload").path("headers")) {
            String name = header.path("name").asText("");
            String value = header.path("value").asText("");
            if ("From".equalsIgnoreCase(name) && !value.isBlank()) {
                from = value;
            } else if ("Subject".equalsIgnoreCase(name) && !value.isBlank()) {
                subject = value;
            }
        }
        String snippet = msg.path("snippet").asText("");
        String combined = (subject.isBlank() ? "" : subject + ": ") + snippet;
        if (combined.isBlank()) {
            combined = "(No subject)";
        }

        long internalDateMs = msg.path("internalDate").asLong(0);
        NotificationRequest req = new NotificationRequest();
        req.setPlatform("gmail");
        req.setExternalId("gmail-" + id);
        req.setSender(from);
        req.setMessage(combined.trim());
        req.setSourceType("Email");
        req.setChannel("gmail");
        req.setRecipientUser(properties.getGmail().getUserId());
        req.setCreatedAt(internalDateMs > 0 ? Instant.ofEpochMilli(internalDateMs) : Instant.now());
        return req;
    }

    void setLastHistoryId(String historyId) {
        this.lastHistoryId.set(historyId);
    }

    private String refreshAccessToken(ConnectorProperties.GmailConfig cfg) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", cfg.getClientId());
        form.add("client_secret", cfg.getClientSecret());
        form.add("refresh_token", cfg.getRefreshToken());
        form.add("grant_type", "refresh_token");

        JsonNode tokenResponse = oauthClient.post()
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);
        return tokenResponse == null ? null : tokenResponse.path("access_token").asText("");
    }

    private static String urlEncode(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
