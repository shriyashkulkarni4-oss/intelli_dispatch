package com.intellidispatch.queue;

import java.time.Instant;

/**
 * Pure-Java contract for items scheduled by {@link NotificationQueue} implementations.
 * Keeps the {@code com.intellidispatch.queue} package free of Spring/JPA/HTTP dependencies.
 */
public interface Prioritizable {

    long tieBreakerId();

    double priorityScore();

    Instant createdAt();
}
