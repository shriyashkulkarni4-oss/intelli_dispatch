package com.intellidispatch.connector;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Manages the lifecycle of all registered {@link SourceConnector} beans and exposes safe status views.
 */
@Service
public class ConnectorManager {

    private static final Logger log = LoggerFactory.getLogger(ConnectorManager.class);

    private final List<SourceConnector> connectors;
    private final ConnectorProperties properties;

    public record ConnectorStatusView(
            String platform,
            String mode,
            boolean enabled,
            boolean running,
            boolean credentialsConfigured
    ) {
    }

    public ConnectorManager(List<SourceConnector> connectors, ConnectorProperties properties) {
        this.connectors = connectors;
        this.properties = properties;
    }

    @PostConstruct
    public void startAll() {
        if (!properties.isAutoStart()) {
            return;
        }
        for (SourceConnector connector : connectors) {
            if (isEnabled(connector.platform())) {
                connector.start();
            }
        }
        log.info("Initialized {} source connectors", connectors.size());
    }

    @PreDestroy
    public void stopAll() {
        for (SourceConnector connector : connectors) {
            try {
                connector.stop();
            } catch (Exception ex) {
                log.warn("Error stopping connector {}: {}", connector.platform(), ex.getMessage());
            }
        }
    }

    public List<ConnectorStatusView> getStatuses() {
        return connectors.stream()
                .map(c -> new ConnectorStatusView(
                        c.platform(),
                        getMode(c.platform()),
                        isEnabled(c.platform()),
                        c.isRunning(),
                        hasCredentials(c.platform())
                ))
                .toList();
    }

    public Map<String, SourceConnector> byPlatform() {
        Map<String, SourceConnector> map = new LinkedHashMap<>();
        for (SourceConnector c : connectors) {
            map.put(c.platform(), c);
        }
        return map;
    }

    private boolean isEnabled(String platform) {
        return switch (platform) {
            case "telegram" -> properties.getTelegram().isEnabled();
            case "github" -> properties.getGithub().isEnabled();
            case "gmail" -> properties.getGmail().isEnabled();
            case "whatsapp" -> properties.getWhatsapp().isEnabled();
            case "instagram" -> properties.getInstagram().isEnabled();
            case "x" -> properties.getX().isEnabled();
            default -> false;
        };
    }

    private String getMode(String platform) {
        return switch (platform) {
            case "telegram" -> properties.getTelegram().getMode();
            case "github" -> properties.getGithub().getMode();
            case "gmail" -> properties.getGmail().getMode();
            case "whatsapp" -> properties.getWhatsapp().getMode();
            case "instagram" -> properties.getInstagram().getMode();
            case "x" -> properties.getX().getMode();
            default -> "simulator";
        };
    }

    private boolean hasCredentials(String platform) {
        return switch (platform) {
            case "telegram" -> !isBlank(properties.getTelegram().getBotToken());
            case "github" -> !isBlank(properties.getGithub().getWebhookSecret());
            case "gmail" -> !isBlank(properties.getGmail().getClientId())
                    && !isBlank(properties.getGmail().getClientSecret())
                    && !isBlank(properties.getGmail().getRefreshToken());
            case "whatsapp" -> !isBlank(properties.getWhatsapp().getVerifyToken())
                    && !isBlank(properties.getWhatsapp().getAppSecret());
            case "instagram" -> !isBlank(properties.getInstagram().getVerifyToken())
                    && !isBlank(properties.getInstagram().getAppSecret());
            case "x" -> !isBlank(properties.getX().getBearerToken())
                    && !isBlank(properties.getX().getUserId());
            default -> false;
        };
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
