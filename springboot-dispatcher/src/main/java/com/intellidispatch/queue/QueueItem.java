package com.intellidispatch.queue;

import java.time.Instant;

/**
 * Lightweight immutable queue element used by pure-Java queues and benchmarks.
 */
public record QueueItem(
        long id,
        double priorityScore,
        Instant createdAt,
        int processingCostMs,
        String channel,
        String recipientUser
) implements Prioritizable {

    public QueueItem(long id, double priorityScore, Instant createdAt) {
        this(id, priorityScore, createdAt, 10, "default", "default-user");
    }

    @Override
    public long tieBreakerId() {
        return id;
    }
}
