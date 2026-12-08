package com.intellidispatch.analysis;

import java.time.Instant;
import java.util.Comparator;

/**
 * Pure-Java immutable item representation for Stages 6-10 DAA modules.
 * Zero Spring, JPA, or HTTP dependencies.
 */
public record AnalysisItem(
        long id,
        double priorityScore,
        Instant createdAt,
        double deadlineHours,
        int processingCostMs,
        String channel,
        String recipientUser
) {
    public static final Comparator<AnalysisItem> BY_PRIORITY_DESC = (a, b) -> {
        int cmp = Double.compare(b.priorityScore(), a.priorityScore());
        if (cmp != 0) {
            return cmp;
        }
        int timeCmp = a.createdAt().compareTo(b.createdAt());
        if (timeCmp != 0) {
            return timeCmp;
        }
        return Long.compare(a.id(), b.id());
    };

    public AnalysisItem(long id, double priorityScore, Instant createdAt) {
        this(id, priorityScore, createdAt, 24.0, 10, "default", "default-user");
    }
}
