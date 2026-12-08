package com.intellidispatch.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.intellidispatch.connector.ConnectorProperties;
import com.intellidispatch.model.Notification;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Stage 12b Receiver: Optional outbound Telegram Bot API {@code sendMessage} delivery
 * to the user's configured chat ID ({@code TELEGRAM_CHAT_ID} + {@code TELEGRAM_BOT_TOKEN}).
 * Never logs tokens or full private message text at INFO level.
 */
@Service
public class TelegramOutboundClient {

    private static final Logger log = LoggerFactory.getLogger(TelegramOutboundClient.class);
    private static final String TELEGRAM_API_BASE = "https://api.telegram.org";

    private final ConnectorProperties connectorProperties;
    private final DeliveryProperties deliveryProperties;
    private final RestClient restClient;

    @Autowired
    public TelegramOutboundClient(
            ConnectorProperties connectorProperties,
            DeliveryProperties deliveryProperties,
            RestClient.Builder restClientBuilder) {
        this(connectorProperties, deliveryProperties, restClientBuilder, TELEGRAM_API_BASE);
    }

    TelegramOutboundClient(
            ConnectorProperties connectorProperties,
            DeliveryProperties deliveryProperties,
            RestClient.Builder restClientBuilder,
            String apiBaseUrl) {
        this.connectorProperties = connectorProperties;
        this.deliveryProperties = deliveryProperties;
        this.restClient = restClientBuilder.baseUrl(apiBaseUrl).build();
    }

    public boolean isConfiguredAndEnabled() {
        String token = connectorProperties.getTelegram().getBotToken();
        String chatId = connectorProperties.getTelegram().getDefaultChatId();
        return deliveryProperties.isTelegramOutboundEnabled()
                && token != null && !token.isBlank()
                && chatId != null && !chatId.isBlank();
    }

    /**
     * Sends a concise dispatch summary to the configured Telegram chat if enabled and configured.
     *
     * @return {@code true} if sent via Bot API, {@code false} if skipped or failed
     */
    public boolean sendNotification(Notification n) {
        if (!isConfiguredAndEnabled()) {
            return false;
        }
        String token = connectorProperties.getTelegram().getBotToken();
        String chatId = connectorProperties.getTelegram().getDefaultChatId();
        String summaryText = String.format(
                "[IntelliDispatch] #%d (%s) | Score: %.1f | From: %s%n%s",
                n.getId(), n.getPlatform(), n.getPriorityScore(), n.getSender(), n.getMessage());

        try {
            JsonNode response = restClient.post()
                    .uri("/bot" + token + "/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", summaryText))
                    .retrieve()
                    .body(JsonNode.class);
            boolean ok = response != null && response.path("ok").asBoolean(false);
            if (!ok) {
                log.warn("Telegram outbound sendMessage returned ok=false for notification id={}", n.getId());
            }
            return ok;
        } catch (Exception ex) {
            log.warn("Telegram outbound sendMessage failed for notification id={}: {}",
                    n.getId(), ex.getClass().getSimpleName());
            return false;
        }
    }
}
