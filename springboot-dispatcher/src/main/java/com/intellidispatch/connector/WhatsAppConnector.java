package com.intellidispatch.connector;

import com.fasterxml.jackson.databind.JsonNode;
import com.intellidispatch.model.NotificationRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Official WhatsApp Business Cloud API (Meta) webhook connector.
 *
 * <p>Note: Receives messages sent to a registered WhatsApp Business number only, not personal chats.
 */
@Component
public class WhatsAppConnector implements SourceConnector {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppConnector.class);

    private final ConnectorProperties properties;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public WhatsAppConnector(ConnectorProperties properties) {
        this.properties = properties;
    }

    @Override
    public String platform() {
        return "whatsapp";
    }

    @Override
    public void start() {
        if (!properties.getWhatsapp().isEnabled()) {
            return;
        }
        running.set(true);
        log.info("WhatsAppConnector active in {} mode (Business Cloud API webhook)",
                properties.getWhatsapp().getMode());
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
     * Maps a Meta WhatsApp Business Cloud API webhook payload into {@link NotificationRequest} items.
     */
    public List<NotificationRequest> mapWebhookPayload(JsonNode payload) {
        List<NotificationRequest> out = new ArrayList<>();
        if (payload == null || payload.isMissingNode()) {
            return out;
        }
        for (JsonNode entry : payload.path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                JsonNode value = change.path("value");
                Map<String, String> contactNames = new HashMap<>();
                for (JsonNode contact : value.path("contacts")) {
                    String waId = contact.path("wa_id").asText("");
                    String name = contact.path("profile").path("name").asText("");
                    if (!waId.isBlank() && !name.isBlank()) {
                        contactNames.put(waId, name);
                    }
                }
                for (JsonNode msg : value.path("messages")) {
                    String msgId = msg.path("id").asText("");
                    String from = msg.path("from").asText("whatsapp-user");
                    String sender = contactNames.getOrDefault(from, from);
                    String body = msg.path("text").path("body").asText("");
                    if (body.isBlank()) {
                        String type = msg.path("type").asText("message");
                        body = msg.path(type).path("caption").asText("[" + type + " message]");
                    }
                    if (msgId.isBlank() || body.isBlank()) {
                        continue;
                    }
                    long epochSec = msg.path("timestamp").asLong(0);

                    NotificationRequest req = new NotificationRequest();
                    req.setPlatform("whatsapp");
                    req.setExternalId("wa-" + msgId);
                    req.setSender(sender);
                    req.setMessage(body);
                    req.setSourceType("Chat");
                    req.setSenderType("User");
                    req.setCategory("General");
                    req.setChannel("whatsapp");
                    req.setRecipientUser(value.path("metadata").path("display_phone_number").asText("business"));
                    req.setCreatedAt(epochSec > 0 ? Instant.ofEpochSecond(epochSec) : Instant.now());
                    out.add(req);
                }
            }
        }
        return out;
    }
}
