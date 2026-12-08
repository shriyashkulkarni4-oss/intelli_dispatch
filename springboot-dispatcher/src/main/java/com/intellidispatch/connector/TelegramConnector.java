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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Official Telegram Bot API connector.
 *
 * <p>Live mode defaults to long-polling {@code getUpdates} (or webhook updates via {@code /webhooks/telegram})
 * using {@code TELEGRAM_BOT_TOKEN}. Never logs bot tokens or full message bodies at INFO level.
 */
@Component
public class TelegramConnector implements SourceConnector {

    private static final Logger log = LoggerFactory.getLogger(TelegramConnector.class);
    private static final String TELEGRAM_API_BASE = "https://api.telegram.org";

    private final ConnectorProperties properties;
    private final NotificationIngestionService ingestionService;
    private final RestClient restClient;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong nextOffset = new AtomicLong(0);
    private volatile String connectedBotUsername = "";
    private ScheduledExecutorService poller;

    @Autowired
    public TelegramConnector(
            ConnectorProperties properties,
            NotificationIngestionService ingestionService,
            RestClient.Builder restClientBuilder) {
        this(properties, ingestionService, restClientBuilder, TELEGRAM_API_BASE);
    }

    TelegramConnector(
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
        return "telegram";
    }

    @Override
    public void start() {
        ConnectorProperties.TelegramConfig cfg = properties.getTelegram();
        if (!cfg.isEnabled()) {
            return;
        }
        if (!running.compareAndSet(false, true)) {
            return;
        }
        if (!cfg.isLiveMode()) {
            log.info("TelegramConnector started in simulator mode");
            return;
        }
        if (cfg.isWebhookEnabled()) {
            log.info("TelegramConnector started in live webhook mode");
            return;
        }
        if (cfg.getBotToken() == null || cfg.getBotToken().isBlank()) {
            log.warn("TelegramConnector configured for live mode but TELEGRAM_BOT_TOKEN is missing; staying idle");
            running.set(false);
            return;
        }
        poller = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "telegram-poller");
            t.setDaemon(true);
            return t;
        });
        long intervalMs = Math.max(1000L, cfg.getPollIntervalMs());
        poller.scheduleWithFixedDelay(this::pollOnceSafe, 500, intervalMs, TimeUnit.MILLISECONDS);
        log.info("TelegramConnector started in live getUpdates polling mode");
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

    public String getConnectedBotUsername() {
        return connectedBotUsername;
    }

    /**
     * Calls Telegram Bot API {@code /getMe} to verify a bot token and cache its username.
     */
    public String verifyBotToken(String token) {
        if (token == null || token.isBlank()) {
            this.connectedBotUsername = "";
            return null;
        }
        JsonNode root = restClient.get()
                .uri("/bot" + token.trim() + "/getMe")
                .retrieve()
                .body(JsonNode.class);
        if (root == null || !root.path("ok").asBoolean(false)) {
            throw new IllegalArgumentException("Telegram rejected the bot token");
        }
        String username = root.path("result").path("username").asText("");
        this.connectedBotUsername = username;
        return username;
    }

    public void pollOnceSafe() {
        if (!running.get()) {
            return;
        }
        try {
            pollOnce();
        } catch (Exception ex) {
            log.warn("Telegram polling cycle failed: {}", ex.getClass().getSimpleName());
        }
    }

    /**
     * Fetches pending Bot API updates from {@code /bot<token>/getUpdates} and ingests them.
     */
    public List<NotificationResponse> pollOnce() {
        String token = properties.getTelegram().getBotToken();
        if (token == null || token.isBlank()) {
            return List.of();
        }
        long offset = nextOffset.get();
        JsonNode root = restClient.get()
                .uri("/bot" + token + "/getUpdates?offset=" + offset + "&timeout=0")
                .retrieve()
                .body(JsonNode.class);
        if (root == null || !root.path("ok").asBoolean(false)) {
            return List.of();
        }
        List<NotificationRequest> batch = new ArrayList<>();
        long highestUpdateId = offset - 1;
        for (JsonNode update : root.path("result")) {
            long updateId = update.path("update_id").asLong(-1);
            if (updateId > highestUpdateId) {
                highestUpdateId = updateId;
            }
            NotificationRequest mapped = mapUpdate(update);
            if (mapped != null) {
                batch.add(mapped);
            }
        }
        if (highestUpdateId >= offset) {
            nextOffset.set(highestUpdateId + 1);
        }
        if (batch.isEmpty()) {
            return List.of();
        }
        return ingestionService.ingestBulk(batch).notifications();
    }

    /**
     * Maps a Telegram Bot API {@code Update} JSON node to {@link NotificationRequest}.
     */
    public NotificationRequest mapUpdate(JsonNode update) {
        if (update == null || update.isMissingNode()) {
            return null;
        }
        JsonNode msg = update.path("message");
        if (msg.isMissingNode() || msg.isNull()) {
            msg = update.path("edited_message");
        }
        if (msg.isMissingNode() || msg.isNull()) {
            msg = update.path("channel_post");
        }
        if (msg.isMissingNode() || msg.isNull()) {
            return null;
        }
        String text = msg.path("text").asText("");
        if (text.isBlank()) {
            text = msg.path("caption").asText("");
        }
        if (text.isBlank()) {
            return null;
        }

        long updateId = update.path("update_id").asLong(0);
        long messageId = msg.path("message_id").asLong(0);
        String externalId = updateId > 0 ? "tg-" + updateId : "tg-msg-" + messageId;

        JsonNode from = msg.path("from");
        String sender = firstNonBlank(
                from.path("username").asText(""),
                buildFullName(from.path("first_name").asText(""), from.path("last_name").asText("")),
                msg.path("chat").path("title").asText(""),
                "telegram-user"
        );
        boolean isBot = from.path("is_bot").asBoolean(false);
        long epochSec = msg.path("date").asLong(0);

        NotificationRequest req = new NotificationRequest();
        req.setPlatform("telegram");
        req.setExternalId(externalId);
        req.setSender(sender);
        req.setMessage(text);
        req.setSourceType("Chat");
        req.setSenderType(isBot ? "Automated" : "User");
        req.setChannel("telegram");
        req.setRecipientUser(msg.path("chat").path("id").asText("default-user"));
        req.setCreatedAt(epochSec > 0 ? Instant.ofEpochSecond(epochSec) : Instant.now());
        return req;
    }

    private static String buildFullName(String first, String last) {
        String combined = (first + " " + last).trim();
        return combined;
    }

    private static String firstNonBlank(String... candidates) {
        for (String c : candidates) {
            if (c != null && !c.isBlank()) {
                return c.trim();
            }
        }
        return "";
    }
}
