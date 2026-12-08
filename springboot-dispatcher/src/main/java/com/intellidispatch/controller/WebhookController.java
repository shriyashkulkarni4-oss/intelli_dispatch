package com.intellidispatch.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellidispatch.connector.ConnectorProperties;
import com.intellidispatch.connector.GitHubConnector;
import com.intellidispatch.connector.InstagramConnector;
import com.intellidispatch.connector.TelegramConnector;
import com.intellidispatch.connector.WebhookSignatureVerifier;
import com.intellidispatch.connector.WhatsAppConnector;
import com.intellidispatch.model.BulkIngestionResponse;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.service.NotificationIngestionService;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Official webhook endpoints under {@code /webhooks/{platform}} with HMAC-SHA256
 * signature verification and Meta challenge verification.
 */
@RestController
@RequestMapping("/webhooks")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final ConnectorProperties properties;
    private final WebhookSignatureVerifier signatureVerifier;
    private final ObjectMapper objectMapper;
    private final NotificationIngestionService ingestionService;
    private final GitHubConnector gitHubConnector;
    private final WhatsAppConnector whatsAppConnector;
    private final InstagramConnector instagramConnector;
    private final TelegramConnector telegramConnector;

    public WebhookController(
            ConnectorProperties properties,
            WebhookSignatureVerifier signatureVerifier,
            ObjectMapper objectMapper,
            NotificationIngestionService ingestionService,
            GitHubConnector gitHubConnector,
            WhatsAppConnector whatsAppConnector,
            InstagramConnector instagramConnector,
            TelegramConnector telegramConnector) {
        this.properties = properties;
        this.signatureVerifier = signatureVerifier;
        this.objectMapper = objectMapper;
        this.ingestionService = ingestionService;
        this.gitHubConnector = gitHubConnector;
        this.whatsAppConnector = whatsAppConnector;
        this.instagramConnector = instagramConnector;
        this.telegramConnector = telegramConnector;
    }

    @GetMapping(value = "/whatsapp", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> verifyWhatsAppWebhook(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.verify_token", required = false) String verifyToken,
            @RequestParam(name = "hub.challenge", required = false) String challenge) {
        return verifyMetaChallenge(mode, verifyToken, challenge, properties.getWhatsapp().getVerifyToken(), "whatsapp");
    }

    @GetMapping(value = "/instagram", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> verifyInstagramWebhook(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.verify_token", required = false) String verifyToken,
            @RequestParam(name = "hub.challenge", required = false) String challenge) {
        return verifyMetaChallenge(mode, verifyToken, challenge, properties.getInstagram().getVerifyToken(), "instagram");
    }

    @PostMapping("/github")
    public ResponseEntity<?> handleGitHubWebhook(
            @RequestHeader(name = "X-GitHub-Event", defaultValue = "unknown") String eventType,
            @RequestHeader(name = "X-GitHub-Delivery", required = false) String deliveryId,
            @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody byte[] rawBody) {
        ConnectorProperties.GitHubConfig cfg = properties.getGithub();
        if (!isHmacAuthorized(rawBody, signature, cfg.getWebhookSecret(), cfg.isLiveMode())) {
            log.warn("Rejected GitHub webhook due to invalid signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid webhook signature"));
        }
        JsonNode payload = parseJson(rawBody);
        NotificationRequest mapped = gitHubConnector.mapWebhookPayload(eventType, deliveryId, payload);
        if (mapped == null) {
            return ResponseEntity.ok(Map.of("status", "ignored", "event", eventType));
        }
        NotificationResponse saved = ingestionService.ingestSingle(mapped);
        return ResponseEntity.status(saved.duplicate() ? HttpStatus.OK : HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/whatsapp")
    public ResponseEntity<?> handleWhatsAppWebhook(
            @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody byte[] rawBody) {
        ConnectorProperties.MetaWebhookConfig cfg = properties.getWhatsapp();
        if (!isHmacAuthorized(rawBody, signature, cfg.getAppSecret(), cfg.isLiveMode())) {
            log.warn("Rejected WhatsApp webhook due to invalid signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid webhook signature"));
        }
        JsonNode payload = parseJson(rawBody);
        List<NotificationRequest> items = whatsAppConnector.mapWebhookPayload(payload);
        if (items.isEmpty()) {
            return ResponseEntity.ok(new BulkIngestionResponse(0, 0, 0, false, List.of()));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ingestionService.ingestBulk(items));
    }

    @PostMapping("/instagram")
    public ResponseEntity<?> handleInstagramWebhook(
            @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody byte[] rawBody) {
        ConnectorProperties.MetaWebhookConfig cfg = properties.getInstagram();
        if (!isHmacAuthorized(rawBody, signature, cfg.getAppSecret(), cfg.isLiveMode())) {
            log.warn("Rejected Instagram webhook due to invalid signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid webhook signature"));
        }
        JsonNode payload = parseJson(rawBody);
        List<NotificationRequest> items = instagramConnector.mapWebhookPayload(payload);
        if (items.isEmpty()) {
            return ResponseEntity.ok(new BulkIngestionResponse(0, 0, 0, false, List.of()));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ingestionService.ingestBulk(items));
    }

    @PostMapping("/telegram")
    public ResponseEntity<?> handleTelegramWebhook(
            @RequestHeader(name = "X-Telegram-Bot-Api-Secret-Token", required = false) String secretHeader,
            @RequestBody byte[] rawBody) {
        String configuredSecret = properties.getTelegram().getWebhookSecret();
        if (configuredSecret != null && !configuredSecret.isBlank()) {
            if (!signatureVerifier.verifyPlainSecret(secretHeader, configuredSecret)) {
                log.warn("Rejected Telegram webhook due to invalid secret header");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid Telegram secret"));
            }
        } else if (properties.getTelegram().isLiveMode() && secretHeader != null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Telegram webhook secret not configured"));
        }
        JsonNode payload = parseJson(rawBody);
        NotificationRequest mapped = telegramConnector.mapUpdate(payload);
        if (mapped == null) {
            return ResponseEntity.ok(Map.of("status", "ignored"));
        }
        NotificationResponse saved = ingestionService.ingestSingle(mapped);
        return ResponseEntity.status(saved.duplicate() ? HttpStatus.OK : HttpStatus.CREATED).body(saved);
    }

    private ResponseEntity<String> verifyMetaChallenge(
            String mode,
            String verifyToken,
            String challenge,
            String expectedToken,
            String platform) {
        if ("subscribe".equals(mode)
                && challenge != null
                && signatureVerifier.verifyPlainSecret(verifyToken, expectedToken)) {
            log.info("Verified {} webhook subscription challenge", platform);
            return ResponseEntity.ok(challenge);
        }
        log.warn("Failed {} webhook verification challenge", platform);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Forbidden");
    }

    private boolean isHmacAuthorized(byte[] rawBody, String signatureHeader, String secret, boolean liveMode) {
        boolean hasSecret = secret != null && !secret.isBlank();
        if (liveMode || hasSecret) {
            return signatureVerifier.verifyHmacSha256(rawBody, signatureHeader, secret);
        }
        // In simulator mode with no secret configured, reject only if an unverified signature header was supplied
        return signatureHeader == null || signatureHeader.isBlank();
    }

    private JsonNode parseJson(byte[] rawBody) {
        try {
            return objectMapper.readTree(rawBody);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Malformed webhook JSON payload");
        }
    }
}
