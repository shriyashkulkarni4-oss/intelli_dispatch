package com.intellidispatch.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.intellidispatch.connector.ConnectorManager;
import com.intellidispatch.connector.ConnectorProperties;
import com.intellidispatch.connector.GmailConnector;
import com.intellidispatch.connector.TelegramConnector;
import com.intellidispatch.connector.WhatsAppConnector;
import com.intellidispatch.model.BulkIngestionResponse;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.service.NotificationIngestionService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes safe operational status and runtime connector controls for platform sources (no secrets).
 */
@RestController
@RequestMapping("/api/connectors")
public class ConnectorController {

    public record TelegramConnectRequest(String botToken, String mode, Long pollIntervalMs) {
    }

    public record GmailConnectRequest(String clientId, String clientSecret, String refreshToken, String mode) {
    }

    public record WhatsAppWebhookTestRequest(String sender, String message, String phoneNumber) {
    }

    private final ConnectorManager connectorManager;
    private final ConnectorProperties properties;
    private final TelegramConnector telegramConnector;
    private final GmailConnector gmailConnector;
    private final WhatsAppConnector whatsAppConnector;
    private final NotificationIngestionService ingestionService;
    private final ObjectMapper objectMapper;

    public ConnectorController(
            ConnectorManager connectorManager,
            ConnectorProperties properties,
            TelegramConnector telegramConnector,
            GmailConnector gmailConnector,
            WhatsAppConnector whatsAppConnector,
            NotificationIngestionService ingestionService,
            ObjectMapper objectMapper) {
        this.connectorManager = connectorManager;
        this.properties = properties;
        this.telegramConnector = telegramConnector;
        this.gmailConnector = gmailConnector;
        this.whatsAppConnector = whatsAppConnector;
        this.ingestionService = ingestionService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/status")
    public ResponseEntity<List<ConnectorManager.ConnectorStatusView>> status() {
        return ResponseEntity.ok(connectorManager.getStatuses());
    }

    @GetMapping("/details")
    public ResponseEntity<Map<String, Object>> details() {
        return ResponseEntity.ok(Map.of(
                "telegramBotUsername", telegramConnector.getConnectedBotUsername(),
                "telegramPollIntervalMs", properties.getTelegram().getPollIntervalMs(),
                "whatsappWebhookPath", "/webhooks/whatsapp",
                "gmailReadonlyScope", GmailConnector.READONLY_SCOPE
        ));
    }

    @PostMapping("/telegram/connect")
    public ResponseEntity<?> connectTelegram(@RequestBody TelegramConnectRequest request) {
        ConnectorProperties.TelegramConfig cfg = properties.getTelegram();
        String targetMode = (request.mode() == null || request.mode().isBlank()) ? "live" : request.mode().trim();

        if ("simulator".equalsIgnoreCase(targetMode)) {
            telegramConnector.stop();
            cfg.setMode("simulator");
            cfg.setEnabled(true);
            telegramConnector.start();
            return ResponseEntity.ok(Map.of(
                    "platform", "telegram",
                    "mode", cfg.getMode(),
                    "running", telegramConnector.isRunning(),
                    "botUsername", telegramConnector.getConnectedBotUsername()
            ));
        }

        String token = request.botToken() != null && !request.botToken().isBlank()
                ? request.botToken().trim()
                : cfg.getBotToken();
        if (token == null || token.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Telegram bot token is required for live mode"));
        }

        try {
            String botUsername = telegramConnector.verifyBotToken(token);
            telegramConnector.stop();
            cfg.setBotToken(token);
            cfg.setMode("live");
            cfg.setWebhookEnabled(false);
            cfg.setEnabled(true);
            if (request.pollIntervalMs() != null && request.pollIntervalMs() >= 1000) {
                cfg.setPollIntervalMs(request.pollIntervalMs());
            }
            telegramConnector.start();
            return ResponseEntity.ok(Map.of(
                    "platform", "telegram",
                    "mode", cfg.getMode(),
                    "running", telegramConnector.isRunning(),
                    "botUsername", botUsername == null ? "" : botUsername
            ));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Could not verify Telegram bot token: " + ex.getMessage()));
        }
    }

    @PostMapping("/gmail/connect")
    public ResponseEntity<?> connectGmail(@RequestBody GmailConnectRequest request) {
        ConnectorProperties.GmailConfig cfg = properties.getGmail();
        String targetMode = (request.mode() == null || request.mode().isBlank()) ? "live" : request.mode().trim();

        if ("simulator".equalsIgnoreCase(targetMode)) {
            gmailConnector.stop();
            cfg.setMode("simulator");
            cfg.setEnabled(true);
            gmailConnector.start();
            return ResponseEntity.ok(Map.of(
                    "platform", "gmail",
                    "mode", cfg.getMode(),
                    "running", gmailConnector.isRunning()
            ));
        }

        if (isBlank(request.clientId()) || isBlank(request.clientSecret()) || isBlank(request.refreshToken())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "clientId, clientSecret, and refreshToken are required for live Gmail"));
        }
        gmailConnector.stop();
        cfg.setClientId(request.clientId().trim());
        cfg.setClientSecret(request.clientSecret().trim());
        cfg.setRefreshToken(request.refreshToken().trim());
        cfg.setMode("live");
        cfg.setEnabled(true);
        gmailConnector.start();

        return ResponseEntity.ok(Map.of(
                "platform", "gmail",
                "mode", cfg.getMode(),
                "running", gmailConnector.isRunning()
        ));
    }

    @PostMapping("/whatsapp/test-webhook")
    public ResponseEntity<BulkIngestionResponse> testWhatsAppWebhook(
            @RequestBody WhatsAppWebhookTestRequest request) {
        String senderName = isBlank(request.sender()) ? "WhatsApp Contact" : request.sender().trim();
        String phone = isBlank(request.phoneNumber()) ? "919876543210" : request.phoneNumber().trim();
        String body = isBlank(request.message())
                ? "Urgent: please review the shared project update within 2 hours."
                : request.message().trim();

        ObjectNode root = objectMapper.createObjectNode();
        ArrayNode entryArr = root.putArray("entry");
        ObjectNode entry = entryArr.addObject();
        ArrayNode changesArr = entry.putArray("changes");
        ObjectNode change = changesArr.addObject();
        ObjectNode value = change.putObject("value");
        value.putObject("metadata").put("display_phone_number", "+15550109999");

        ObjectNode contact = value.putArray("contacts").addObject();
        contact.put("wa_id", phone);
        contact.putObject("profile").put("name", senderName);

        ObjectNode msg = value.putArray("messages").addObject();
        msg.put("id", "wamid.test." + UUID.randomUUID().toString().substring(0, 8));
        msg.put("from", phone);
        msg.put("timestamp", String.valueOf(Instant.now().getEpochSecond()));
        msg.put("type", "text");
        msg.putObject("text").put("body", body);

        List<NotificationRequest> mapped = whatsAppConnector.mapWebhookPayload(root);
        return ResponseEntity.status(HttpStatus.CREATED).body(ingestionService.ingestBulk(mapped));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
