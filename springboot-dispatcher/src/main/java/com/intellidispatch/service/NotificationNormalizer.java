package com.intellidispatch.service;

import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationStatus;
import java.time.Instant;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Stage 3 normalizer: validates/cleans fields and derives missing ML features
 * (urgency, baseImportance, deadlineHours, sourceType, senderType, category) using documented rules.
 */
@Service
public class NotificationNormalizer {

    private static final Pattern HOURS_PATTERN =
            Pattern.compile("(?:in|within)\\s+(\\d+(?:\\.\\d+)?)\\s*(?:hours?|hrs?|h)\\b|\\b(\\d+(?:\\.\\d+)?)h\\b",
                    Pattern.CASE_INSENSITIVE);
    private static final Pattern MINUTES_PATTERN =
            Pattern.compile("(?:in|within)\\s+(\\d+)\\s*(?:minutes?|mins?|m)\\b",
                    Pattern.CASE_INSENSITIVE);

    /**
     * Converts a validated {@link NotificationRequest} into a normalized {@link Notification}
     * in the {@link NotificationStatus#RECEIVED} state.
     */
    public Notification normalize(NotificationRequest request) {
        String platform = DeduplicationService.normalizePlatform(request.getPlatform());
        String externalId = trimToNull(request.getExternalId());
        String sender = request.getSender().trim();
        String message = request.getMessage().trim();
        String lowerMsg = message.toLowerCase(Locale.ROOT);

        String sourceType = isBlank(request.getSourceType())
                ? defaultSourceType(platform)
                : request.getSourceType().trim();

        String senderType = isBlank(request.getSenderType())
                ? inferSenderType(sender, lowerMsg)
                : request.getSenderType().trim();

        String category = isBlank(request.getCategory())
                ? inferCategory(platform, lowerMsg)
                : request.getCategory().trim();

        int urgency = deriveUrgency(request.getUrgency(), senderType, lowerMsg);
        int baseImportance = deriveBaseImportance(request.getBaseImportance(), senderType, category);
        double deadlineHours = deriveDeadlineHours(request.getDeadlineHours(), lowerMsg);
        int processingCostMs = request.getProcessingCostMs() != null
                ? Math.max(1, request.getProcessingCostMs())
                : 10 + Math.min(90, message.length() / 10);

        String channel = isBlank(request.getChannel()) ? platform : request.getChannel().trim();
        String recipientUser = isBlank(request.getRecipientUser()) ? "default-user" : request.getRecipientUser().trim();
        Instant createdAt = request.getCreatedAt() != null ? request.getCreatedAt() : Instant.now();

        Notification notification = new Notification();
        notification.setPlatform(platform);
        notification.setExternalId(externalId);
        notification.setSender(sender);
        notification.setMessage(message);
        notification.setSourceType(sourceType);
        notification.setSenderType(senderType);
        notification.setCategory(category);
        notification.setUrgency(urgency);
        notification.setBaseImportance(baseImportance);
        notification.setDeadlineHours(deadlineHours);
        notification.setPriorityScore(0.0);
        notification.setStatus(NotificationStatus.RECEIVED);
        notification.setAttempts(0);
        notification.setProcessingCostMs(processingCostMs);
        notification.setChannel(channel);
        notification.setRecipientUser(recipientUser);
        notification.setCreatedAt(createdAt);
        return notification;
    }

    private static int deriveUrgency(Integer explicitUrgency, String senderType, String lowerMsg) {
        int defaultUrgency = ("User".equalsIgnoreCase(senderType) || "Friend".equalsIgnoreCase(senderType)) ? 2 : 3;
        int base = explicitUrgency != null ? clampInt(explicitUrgency, 1, 5) : defaultUrgency;
        if (containsAny(lowerMsg,
                "critical", "outage", "emergency", "immediately", "sev1", "p0",
                "accident", "hospital", "crashed", "broke down", "stuck", "help me", "server down")) {
            base = Math.max(base, 5);
        } else if (containsAny(lowerMsg,
                "urgent", "asap", "deadline", "due", "overdue", "action required",
                "viva", "exam", "quiz", "interview", "submit", "submission", "call me", "rescheduled")) {
            base = Math.max(base, 4);
        } else if (containsAny(lowerMsg,
                "coffee", "meme", "gaming", "party", "weekend", "movie", "discount", "newsletter", "sale")) {
            base = Math.min(base, 2);
        }
        return clampInt(base, 1, 5);
    }

    private static int deriveBaseImportance(Integer explicitImportance, String senderType, String category) {
        if (explicitImportance != null) {
            return clampInt(explicitImportance, 1, 5);
        }
        if ("Professor".equalsIgnoreCase(senderType)
                || "Family".equalsIgnoreCase(senderType)
                || "Manager".equalsIgnoreCase(senderType)
                || "Client".equalsIgnoreCase(senderType)
                || "Security".equalsIgnoreCase(category)
                || "System".equalsIgnoreCase(category)) {
            return 4;
        }
        if ("User".equalsIgnoreCase(senderType) || "Friend".equalsIgnoreCase(senderType)) {
            return 2;
        }
        return 3;
    }

    private static double deriveDeadlineHours(Double explicitDeadline, String lowerMsg) {
        if (explicitDeadline != null) {
            return Math.max(0.0, explicitDeadline);
        }
        Matcher minMatcher = MINUTES_PATTERN.matcher(lowerMsg);
        if (minMatcher.find()) {
            double minutes = Double.parseDouble(minMatcher.group(1));
            return Math.max(0.1, Math.round((minutes / 60.0) * 100.0) / 100.0);
        }
        Matcher hourMatcher = HOURS_PATTERN.matcher(lowerMsg);
        if (hourMatcher.find()) {
            String val = hourMatcher.group(1) != null ? hourMatcher.group(1) : hourMatcher.group(2);
            return Math.max(0.1, Double.parseDouble(val));
        }
        if (containsAny(lowerMsg, "immediately", "right now", "asap", "emergency", "call me", "hospital", "broke down")) {
            return 1.0;
        }
        if (containsAny(lowerMsg, "viva", "interview", "exam", "quiz")) {
            return 4.0;
        }
        if (containsAny(lowerMsg, "today", "tonight", "eod")) {
            return 6.0;
        }
        if (containsAny(lowerMsg, "tomorrow")) {
            return 24.0;
        }
        if (containsAny(lowerMsg, "coffee", "meme", "gaming", "weekend", "party", "newsletter", "sale")) {
            return 48.0;
        }
        return 24.0;
    }

    private static String defaultSourceType(String platform) {
        return switch (platform) {
            case "telegram", "whatsapp" -> "Chat";
            case "github" -> "GitHub";
            case "gmail" -> "Email";
            case "instagram", "x", "linkedin" -> "Social";
            default -> "System";
        };
    }

    private static String inferSenderType(String sender, String lowerMsg) {
        String lowerSender = sender.toLowerCase(Locale.ROOT);
        if (containsAny(lowerSender, "prof", "dr.", "faculty", "dean")) {
            return "Professor";
        }
        if (containsAny(lowerSender, "mom", "dad", "mother", "father", "sister", "brother", "family", "parents")) {
            return "Family";
        }
        if (containsAny(lowerSender, "manager", "lead", "director", "ceo", "hod")) {
            return "Manager";
        }
        if (containsAny(lowerSender, "client", "customer", "placement", "hr", "recruiter")) {
            return "Client";
        }
        if (containsAny(lowerSender, "bot", "github", "ci", "alert", "noreply", "system", "monitor")) {
            return "Automated";
        }
        if (containsAny(lowerMsg, "ci failed", "build failed", "security alert")) {
            return "Automated";
        }
        return "User";
    }

    private static String inferCategory(String platform, String lowerMsg) {
        if (containsAny(lowerMsg, "assignment", "exam", "quiz", "lecture", "grade", "submission", "course")) {
            return "Academic";
        }
        if (containsAny(lowerMsg, "security", "outage", "down", "alert", "vulnerability", "500")) {
            return "System";
        }
        if ("github".equals(platform) || containsAny(lowerMsg, "pr ", "pull request", "issue", "commit", "deploy", "build")) {
            return "Development";
        }
        return "General";
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String trimToNull(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        return s.trim();
    }
}
