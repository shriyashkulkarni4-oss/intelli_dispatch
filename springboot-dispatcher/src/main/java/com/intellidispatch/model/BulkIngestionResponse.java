package com.intellidispatch.model;

import java.util.List;

/**
 * Summary response for bulk ingestion and simulator runs.
 */
public record BulkIngestionResponse(
        int submitted,
        int accepted,
        int duplicatesDropped,
        boolean priorityFallbackUsed,
        List<NotificationResponse> notifications
) {
}
