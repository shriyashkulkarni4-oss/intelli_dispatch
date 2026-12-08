package com.intellidispatch.connector;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for all official platform connectors.
 * Credentials are supplied only through environment variables or gitignored {@code application-local.yml}.
 */
@Component
@ConfigurationProperties(prefix = "connector")
public class ConnectorProperties {

    private boolean autoStart = true;
    private TelegramConfig telegram = new TelegramConfig();
    private GitHubConfig github = new GitHubConfig();
    private GmailConfig gmail = new GmailConfig();
    private MetaWebhookConfig whatsapp = new MetaWebhookConfig();
    private MetaWebhookConfig instagram = new MetaWebhookConfig();
    private XConfig x = new XConfig();

    public boolean isAutoStart() {
        return autoStart;
    }

    public void setAutoStart(boolean autoStart) {
        this.autoStart = autoStart;
    }

    public TelegramConfig getTelegram() {
        return telegram;
    }

    public void setTelegram(TelegramConfig telegram) {
        this.telegram = telegram;
    }

    public GitHubConfig getGithub() {
        return github;
    }

    public void setGithub(GitHubConfig github) {
        this.github = github;
    }

    public GmailConfig getGmail() {
        return gmail;
    }

    public void setGmail(GmailConfig gmail) {
        this.gmail = gmail;
    }

    public MetaWebhookConfig getWhatsapp() {
        return whatsapp;
    }

    public void setWhatsapp(MetaWebhookConfig whatsapp) {
        this.whatsapp = whatsapp;
    }

    public MetaWebhookConfig getInstagram() {
        return instagram;
    }

    public void setInstagram(MetaWebhookConfig instagram) {
        this.instagram = instagram;
    }

    public XConfig getX() {
        return x;
    }

    public void setX(XConfig x) {
        this.x = x;
    }

    public static class BaseConnectorConfig {
        private boolean enabled = true;
        private String mode = "simulator";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getMode() {
            return mode;
        }

        public void setMode(String mode) {
            this.mode = mode;
        }

        public boolean isLiveMode() {
            return "live".equalsIgnoreCase(mode);
        }
    }

    public static class TelegramConfig extends BaseConnectorConfig {
        private String botToken = "";
        private String webhookSecret = "";
        private String defaultChatId = "";
        private long pollIntervalMs = 3000;
        private boolean webhookEnabled = false;

        public String getBotToken() {
            return botToken;
        }

        public void setBotToken(String botToken) {
            this.botToken = botToken;
        }

        public String getWebhookSecret() {
            return webhookSecret;
        }

        public void setWebhookSecret(String webhookSecret) {
            this.webhookSecret = webhookSecret;
        }

        public String getDefaultChatId() {
            return defaultChatId;
        }

        public void setDefaultChatId(String defaultChatId) {
            this.defaultChatId = defaultChatId;
        }

        public long getPollIntervalMs() {
            return pollIntervalMs;
        }

        public void setPollIntervalMs(long pollIntervalMs) {
            this.pollIntervalMs = pollIntervalMs;
        }

        public boolean isWebhookEnabled() {
            return webhookEnabled;
        }

        public void setWebhookEnabled(boolean webhookEnabled) {
            this.webhookEnabled = webhookEnabled;
        }
    }

    public static class GitHubConfig extends BaseConnectorConfig {
        private String webhookSecret = "";

        public String getWebhookSecret() {
            return webhookSecret;
        }

        public void setWebhookSecret(String webhookSecret) {
            this.webhookSecret = webhookSecret;
        }
    }

    public static class GmailConfig extends BaseConnectorConfig {
        private String clientId = "";
        private String clientSecret = "";
        private String refreshToken = "";
        private String userId = "me";
        private long pollIntervalMs = 30000;

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String getClientSecret() {
            return clientSecret;
        }

        public void setClientSecret(String clientSecret) {
            this.clientSecret = clientSecret;
        }

        public String getRefreshToken() {
            return refreshToken;
        }

        public void setRefreshToken(String refreshToken) {
            this.refreshToken = refreshToken;
        }

        public String getUserId() {
            return userId;
        }

        public void setUserId(String userId) {
            this.userId = userId;
        }

        public long getPollIntervalMs() {
            return pollIntervalMs;
        }

        public void setPollIntervalMs(long pollIntervalMs) {
            this.pollIntervalMs = pollIntervalMs;
        }
    }

    public static class MetaWebhookConfig extends BaseConnectorConfig {
        private String verifyToken = "";
        private String appSecret = "";

        public String getVerifyToken() {
            return verifyToken;
        }

        public void setVerifyToken(String verifyToken) {
            this.verifyToken = verifyToken;
        }

        public String getAppSecret() {
            return appSecret;
        }

        public void setAppSecret(String appSecret) {
            this.appSecret = appSecret;
        }
    }

    public static class XConfig extends BaseConnectorConfig {
        private String bearerToken = "";
        private String userId = "";
        private long pollIntervalMs = 60000;

        public String getBearerToken() {
            return bearerToken;
        }

        public void setBearerToken(String bearerToken) {
            this.bearerToken = bearerToken;
        }

        public String getUserId() {
            return userId;
        }

        public void setUserId(String userId) {
            this.userId = userId;
        }

        public long getPollIntervalMs() {
            return pollIntervalMs;
        }

        public void setPollIntervalMs(long pollIntervalMs) {
            this.pollIntervalMs = pollIntervalMs;
        }
    }
}
