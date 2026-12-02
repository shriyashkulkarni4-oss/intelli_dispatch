package com.intellidispatch.model;

import java.time.Instant;

/**
 * API response view for a notification record.
 */
public record NotificationResponse(
        Long id,
        String platform,
        String externalId,
        String sender,
        String message,
        String sourceType,
        String senderType,
        String category,
        int urgency,
        int baseImportance,
        double deadlineHours,
        double priorityScore,
        NotificationStatus status,
        int attempts,
        String failureReason,
        int processingCostMs,
        String channel,
        String recipientUser,
        Instant createdAt,
        Instant prioritizedAt,
        Instant processedAt,
        boolean duplicate,
        boolean priorityFallbackUsed
) {
    public static NotificationResponse from(Notification n, boolean duplicate, boolean priorityFallbackUsed) {
        return new NotificationResponse(
                n.getId(),
                n.getPlatform(),
                n.getExternalId(),
                n.getSender(),
                n.getMessage(),
                n.getSourceType(),
                n.getSenderType(),
                n.getCategory(),
                n.getUrgency(),
                n.getBaseImportance(),
                n.getDeadlineHours(),
                n.getPriorityScore(),
                n.getStatus(),
                n.getAttempts(),
                n.getFailureReason(),
                n.getProcessingCostMs(),
                n.getChannel(),
                n.getRecipientUser(),
                n.getCreatedAt(),
                n.getPrioritizedAt(),
                n.getProcessedAt(),
                duplicate,
                priorityFallbackUsed
        );
    }

    public static NotificationResponse from(Notification n) {
        return from(n, false, false);
    }
}
