package com.intellidispatch.connector;

import com.fasterxml.jackson.databind.JsonNode;
import com.intellidispatch.model.NotificationRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Official Instagram Graph API / Messenger Platform webhook connector for Business/Creator accounts
 * (messages, comments, mentions).
 *
 * <p>Note: Does not receive personal-account DMs.
 */
@Component
public class InstagramConnector implements SourceConnector {

    private static final Logger log = LoggerFactory.getLogger(InstagramConnector.class);

    private final ConnectorProperties properties;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public InstagramConnector(ConnectorProperties properties) {
        this.properties = properties;
    }

    @Override
    public String platform() {
        return "instagram";
    }

    @Override
    public void start() {
        if (!properties.getInstagram().isEnabled()) {
            return;
        }
        running.set(true);
        log.info("InstagramConnector active in {} mode (Graph API Business/Creator webhook)",
                properties.getInstagram().getMode());
    }

    @Override
    public void stop() {
        running.set(false);
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    /**
     * Maps Instagram Graph API {@code messaging} and {@code changes} (comments/mentions) webhook events.
     */
    public List<NotificationRequest> mapWebhookPayload(JsonNode payload) {
        List<NotificationRequest> out = new ArrayList<>();
        if (payload == null || payload.isMissingNode()) {
            return out;
        }
        for (JsonNode entry : payload.path("entry")) {
            long entryTimeSec = entry.path("time").asLong(0);

            for (JsonNode messaging : entry.path("messaging")) {
                JsonNode messageNode = messaging.path("message");
                String mid = messageNode.path("mid").asText("");
                String text = messageNode.path("text").asText("");
                if (mid.isBlank() || text.isBlank() || messageNode.path("is_echo").asBoolean(false)) {
                    continue;
                }
                String senderId = messaging.path("sender").path("id").asText("ig-user");
                long tsMs = messaging.path("timestamp").asLong(0);

                NotificationRequest req = new NotificationRequest();
                req.setPlatform("instagram");
                req.setExternalId("ig-msg-" + mid);
                req.setSender(senderId);
                req.setMessage(text);
                req.setSourceType("Social");
                req.setSenderType("User");
                req.setCategory("General");
                req.setChannel("instagram");
                req.setRecipientUser(messaging.path("recipient").path("id").asText("ig-business"));
                req.setCreatedAt(tsMs > 0 ? Instant.ofEpochMilli(tsMs) : Instant.now());
                out.add(req);
            }

            for (JsonNode change : entry.path("changes")) {
                String field = change.path("field").asText("");
                JsonNode value = change.path("value");
                if ("comments".equalsIgnoreCase(field) || "mentions".equalsIgnoreCase(field)) {
                    String itemId = value.path("id").asText(value.path("comment_id").asText(""));
                    String text = value.path("text").asText("");
                    if (itemId.isBlank() || text.isBlank()) {
                        continue;
                    }
                    String sender = value.path("from").path("username").asText(
                            value.path("from").path("id").asText("ig-user"));

                    NotificationRequest req = new NotificationRequest();
                    req.setPlatform("instagram");
                    req.setExternalId("ig-" + field + "-" + itemId);
                    req.setSender(sender);
                    req.setMessage("[" + field + "] " + text);
                    req.setSourceType("Social");
                    req.setSenderType("User");
                    req.setCategory("General");
                    req.setChannel("instagram");
                    req.setRecipientUser("ig-business");
                    req.setCreatedAt(entryTimeSec > 0 ? Instant.ofEpochSecond(entryTimeSec) : Instant.now());
                    out.add(req);
                }
            }
        }
        return out;
    }
}
