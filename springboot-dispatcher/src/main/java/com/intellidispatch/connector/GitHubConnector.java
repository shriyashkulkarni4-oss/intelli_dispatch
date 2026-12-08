package com.intellidispatch.connector;

import com.fasterxml.jackson.databind.JsonNode;
import com.intellidispatch.model.NotificationRequest;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Official GitHub Webhook connector ({@code issues}, {@code pull_request}, {@code issue_comment},
 * {@code pull_request_review_comment}) verified via {@code X-Hub-Signature-256}.
 */
@Component
public class GitHubConnector implements SourceConnector {

    private static final Logger log = LoggerFactory.getLogger(GitHubConnector.class);

    private final ConnectorProperties properties;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public GitHubConnector(ConnectorProperties properties) {
        this.properties = properties;
    }

    @Override
    public String platform() {
        return "github";
    }

    @Override
    public void start() {
        if (!properties.getGithub().isEnabled()) {
            return;
        }
        running.set(true);
        log.info("GitHubConnector active in {} mode (webhook)", properties.getGithub().getMode());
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
     * Maps an incoming GitHub webhook JSON payload into a {@link NotificationRequest}.
     * Returns {@code null} for {@code ping} or unsupported event payloads without actionable text.
     */
    public NotificationRequest mapWebhookPayload(String eventType, String deliveryId, JsonNode payload) {
        if (payload == null || payload.isMissingNode() || "ping".equalsIgnoreCase(eventType)) {
            return null;
        }

        String repo = payload.path("repository").path("full_name").asText("repo");
        String action = payload.path("action").asText("event");
        JsonNode senderNode = payload.path("sender");
        String sender = senderNode.path("login").asText("github-user");
        String senderType = "Bot".equalsIgnoreCase(senderNode.path("type").asText("")) ? "Automated" : "User";

        String messageText = buildEventMessage(eventType, action, repo, payload);
        if (messageText == null || messageText.isBlank()) {
            return null;
        }

        String externalId = buildExternalId(eventType, deliveryId, payload);

        NotificationRequest req = new NotificationRequest();
        req.setPlatform("github");
        req.setExternalId(externalId);
        req.setSender(sender);
        req.setMessage(messageText);
        req.setSourceType("GitHub");
        req.setSenderType(senderType);
        req.setCategory("Development");
        req.setChannel("github");
        req.setRecipientUser(repo);
        req.setCreatedAt(Instant.now());
        return req;
    }

    private static String buildEventMessage(String eventType, String action, String repo, JsonNode payload) {
        String event = eventType == null ? "" : eventType.toLowerCase();
        return switch (event) {
            case "issues" -> {
                JsonNode issue = payload.path("issue");
                String title = issue.path("title").asText("");
                int number = issue.path("number").asInt(0);
                yield String.format("[%s] Issue #%d %s: %s", repo, number, action, title).trim();
            }
            case "pull_request" -> {
                JsonNode pr = payload.path("pull_request");
                String title = pr.path("title").asText("");
                int number = pr.path("number").asInt(0);
                yield String.format("[%s] PR #%d %s: %s", repo, number, action, title).trim();
            }
            case "issue_comment", "pull_request_review_comment" -> {
                String body = payload.path("comment").path("body").asText("");
                int num = payload.path("issue").path("number").asInt(payload.path("pull_request").path("number").asInt(0));
                String excerpt = body.length() > 200 ? body.substring(0, 200) + "..." : body;
                yield String.format("[%s] Comment on #%d: %s", repo, num, excerpt).trim();
            }
            default -> {
                String summary = payload.path("head_commit").path("message").asText("");
                if (summary.isBlank()) {
                    yield null;
                }
                yield String.format("[%s] %s: %s", repo, event, summary).trim();
            }
        };
    }

    private static String buildExternalId(String eventType, String deliveryId, JsonNode payload) {
        if (deliveryId != null && !deliveryId.isBlank()) {
            return "gh-" + deliveryId.trim();
        }
        String event = eventType == null ? "event" : eventType.toLowerCase();
        String action = payload.path("action").asText("x");
        long itemId = payload.path("comment").path("id").asLong(
                payload.path("issue").path("id").asLong(
                        payload.path("pull_request").path("id").asLong(0)));
        return "gh-" + event + "-" + action + "-" + itemId;
    }
}
