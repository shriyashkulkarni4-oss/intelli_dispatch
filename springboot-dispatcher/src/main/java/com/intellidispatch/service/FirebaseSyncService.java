package com.intellidispatch.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Syncs notifications, contacts, contact roles, and availability settings
 * to Firebase Realtime Database via its official REST API when {@code FIREBASE_DATABASE_URL}
 * is configured in {@code .env}.
 */
@Service
public class FirebaseSyncService {

    private static final Logger log = LoggerFactory.getLogger(FirebaseSyncService.class);

    private final DotEnvLoader env;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public FirebaseSyncService(DotEnvLoader env, ObjectMapper objectMapper, RestClient.Builder builder) {
        this.env = env;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(Duration.ofMillis(4000));
        rf.setReadTimeout(Duration.ofMillis(6000));
        this.restClient = builder.clone().requestFactory(rf).build();
    }

    public boolean isConfigured() {
        return !normalizeBaseUrl(env.get("FIREBASE_DATABASE_URL")).isBlank();
    }

    public String databaseHost() {
        String url = normalizeBaseUrl(env.get("FIREBASE_DATABASE_URL"));
        if (url.isBlank()) {
            return "";
        }
        return url.replaceFirst("^https?://", "");
    }

    public void saveNotification(Notification n) {
        if (!isConfigured() || n.getId() == null) {
            return;
        }
        try {
            Map<String, Object> doc = new LinkedHashMap<>();
            doc.put("id", n.getId());
            doc.put("platform", n.getPlatform());
            doc.put("externalId", n.getExternalId());
            doc.put("sender", n.getSender());
            doc.put("message", n.getMessage());
            doc.put("sourceType", n.getSourceType());
            doc.put("senderType", n.getSenderType());
            doc.put("category", n.getCategory());
            doc.put("urgency", n.getUrgency());
            doc.put("baseImportance", n.getBaseImportance());
            doc.put("deadlineHours", n.getDeadlineHours());
            doc.put("priorityScore", n.getPriorityScore());
            doc.put("status", n.getStatus().name());
            doc.put("attempts", n.getAttempts());
            doc.put("failureReason", n.getFailureReason());
            doc.put("processingCostMs", n.getProcessingCostMs());
            doc.put("channel", n.getChannel());
            doc.put("recipientUser", n.getRecipientUser());
            doc.put("createdAt", n.getCreatedAt() != null ? n.getCreatedAt().toString() : Instant.now().toString());
            doc.put("prioritizedAt", n.getPrioritizedAt() != null ? n.getPrioritizedAt().toString() : null);
            doc.put("processedAt", n.getProcessedAt() != null ? n.getProcessedAt().toString() : null);
            doc.put("ratingSource", n.getRatingSource());
            doc.put("aiReason", n.getAiReason());
            putJson("/intellidispatch/notifications/" + n.getId() + ".json", doc);
        } catch (Exception ex) {
            log.warn("Firebase sync notification failed: {}", ex.getMessage());
        }
    }

    public List<Notification> fetchAllNotifications() {
        List<Notification> list = new ArrayList<>();
        if (!isConfigured()) {
            return list;
        }
        try {
            JsonNode root = getJson("/intellidispatch/notifications.json");
            if (root == null || root.isNull() || root.isMissingNode()) {
                return list;
            }
            for (JsonNode node : root) {
                if (node == null || node.isNull() || !node.isObject()) {
                    continue;
                }
                Notification n = new Notification();
                n.setPlatform(node.path("platform").asText("manual"));
                String extId = node.path("externalId").asText("");
                n.setExternalId(extId.isBlank() ? null : extId);
                n.setSender(node.path("sender").asText("Unknown"));
                n.setMessage(node.path("message").asText(""));
                n.setSourceType(node.path("sourceType").asText("Chat"));
                n.setSenderType(node.path("senderType").asText("User"));
                n.setCategory(node.path("category").asText("General"));
                n.setUrgency(node.path("urgency").asInt(3));
                n.setBaseImportance(node.path("baseImportance").asInt(3));
                n.setDeadlineHours(node.path("deadlineHours").asDouble(24.0));
                n.setPriorityScore(node.path("priorityScore").asDouble(50.0));
                try {
                    n.setStatus(NotificationStatus.valueOf(node.path("status").asText("PRIORITIZED")));
                } catch (Exception e) {
                    n.setStatus(NotificationStatus.PRIORITIZED);
                }
                n.setAttempts(node.path("attempts").asInt(0));
                String fail = node.path("failureReason").asText("");
                n.setFailureReason(fail.isBlank() ? null : fail);
                n.setProcessingCostMs(node.path("processingCostMs").asInt(15));
                n.setChannel(node.path("channel").asText(n.getPlatform()));
                n.setRecipientUser(node.path("recipientUser").asText("default-user"));
                n.setCreatedAt(parseInstant(node.path("createdAt").asText(""), Instant.now()));
                String prioAt = node.path("prioritizedAt").asText("");
                n.setPrioritizedAt(prioAt.isBlank() ? null : parseInstant(prioAt, null));
                String procAt = node.path("processedAt").asText("");
                n.setProcessedAt(procAt.isBlank() ? null : parseInstant(procAt, null));
                String rs = node.path("ratingSource").asText("");
                n.setRatingSource(rs.isBlank() ? null : rs);
                String ar = node.path("aiReason").asText("");
                n.setAiReason(ar.isBlank() ? null : ar);
                list.add(n);
            }
        } catch (Exception ex) {
            log.warn("Firebase fetch notifications failed: {}", ex.getMessage());
        }
        return list;
    }

    public void deleteAllNotifications() {
        if (!isConfigured()) {
            return;
        }
        try {
            deletePath("/intellidispatch/notifications.json");
        } catch (Exception ex) {
            log.warn("Firebase clear notifications failed: {}", ex.getMessage());
        }
    }

    public void deleteNotificationById(Long id) {
        if (!isConfigured() || id == null) {
            return;
        }
        try {
            deletePath("/intellidispatch/notifications/" + id + ".json");
        } catch (Exception ex) {
            log.warn("Firebase delete notification id={} failed: {}", id, ex.getMessage());
        }
    }

    public void saveContact(String email, String name, Instant lastSeenAt) {
        if (!isConfigured() || email == null || email.isBlank()) {
            return;
        }
        try {
            putJson("/intellidispatch/contacts/" + safeKey(email) + ".json", Map.of(
                    "email", email,
                    "name", name,
                    "lastSeenAt", lastSeenAt.toString()
            ));
        } catch (Exception ex) {
            log.warn("Firebase save contact failed: {}", ex.getMessage());
        }
    }

    public JsonNode fetchContacts() {
        if (!isConfigured()) {
            return null;
        }
        try {
            return getJson("/intellidispatch/contacts.json");
        } catch (Exception ex) {
            log.warn("Firebase fetch contacts failed: {}", ex.getMessage());
            return null;
        }
    }

    public void saveContactRole(String ownerEmail, String contactEmail, String role) {
        if (!isConfigured()) {
            return;
        }
        try {
            putJson("/intellidispatch/contactRoles/" + safeKey(ownerEmail) + "/" + safeKey(contactEmail) + ".json",
                    Map.of("ownerEmail", ownerEmail, "contactEmail", contactEmail, "role", role));
        } catch (Exception ex) {
            log.warn("Firebase save contact role failed: {}", ex.getMessage());
        }
    }

    public JsonNode fetchContactRoles() {
        if (!isConfigured()) {
            return null;
        }
        try {
            return getJson("/intellidispatch/contactRoles.json");
        } catch (Exception ex) {
            log.warn("Firebase fetch contact roles failed: {}", ex.getMessage());
            return null;
        }
    }

    public void saveAvailabilityState(Object statePayload) {
        saveAvailabilityState("default", statePayload);
    }

    public void saveAvailabilityState(String ownerEmail, Object statePayload) {
        if (!isConfigured()) {
            return;
        }
        String key = (ownerEmail == null || ownerEmail.isBlank()) ? "default" : safeKey(ownerEmail);
        try {
            putJson("/intellidispatch/settings/availabilityByUser/" + key + ".json", statePayload);
        } catch (Exception ex) {
            log.warn("Firebase save availability failed: {}", ex.getMessage());
        }
    }

    public JsonNode fetchAvailabilityState() {
        return fetchAvailabilityState("default");
    }

    public JsonNode fetchAvailabilityState(String ownerEmail) {
        if (!isConfigured()) {
            return null;
        }
        String key = (ownerEmail == null || ownerEmail.isBlank()) ? "default" : safeKey(ownerEmail);
        try {
            JsonNode perUser = getJson("/intellidispatch/settings/availabilityByUser/" + key + ".json");
            if (perUser != null && perUser.isObject()) {
                return perUser;
            }
            if ("default".equals(key)) {
                return getJson("/intellidispatch/settings/availability.json");
            }
            return null;
        } catch (Exception ex) {
            log.warn("Firebase fetch availability failed: {}", ex.getMessage());
            return null;
        }
    }

    private void putJson(String path, Object payload) {
        restClient.put()
                .uri(buildUrl(path))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    private JsonNode getJson(String path) {
        String body = restClient.get()
                .uri(buildUrl(path))
                .retrieve()
                .body(String.class);
        if (body == null || body.isBlank() || "null".equals(body.trim())) {
            return null;
        }
        try {
            return objectMapper.readTree(body);
        } catch (Exception ex) {
            return null;
        }
    }

    private void deletePath(String path) {
        restClient.delete()
                .uri(buildUrl(path))
                .retrieve()
                .toBodilessEntity();
    }

    private String buildUrl(String path) {
        String base = normalizeBaseUrl(env.get("FIREBASE_DATABASE_URL"));
        String auth = env.get("FIREBASE_AUTH_TOKEN");
        if (auth.isBlank()) {
            return base + path;
        }
        return base + path + "?auth=" + auth;
    }

    private static String normalizeBaseUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String trimmed = raw.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    public static String safeKey(String raw) {
        return raw == null ? "unknown" : raw.trim().toLowerCase()
                .replace(".", "_dot_")
                .replace("#", "_")
                .replace("$", "_")
                .replace("[", "_")
                .replace("]", "_")
                .replace("/", "_");
    }

    private static Instant parseInstant(String iso, Instant fallback) {
        if (iso == null || iso.isBlank()) {
            return fallback;
        }
        try {
            return Instant.parse(iso);
        } catch (Exception ex) {
            return fallback;
        }
    }
}
