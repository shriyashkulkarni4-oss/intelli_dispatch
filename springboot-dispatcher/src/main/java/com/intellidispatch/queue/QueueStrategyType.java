package com.intellidispatch.queue;

import java.util.Locale;

/**
 * Supported Stage 5 queue strategies and pure-Java factory.
 */
public enum QueueStrategyType {
    FIFO,
    SORTED_LIST,
    HEAP_PRIORITY_QUEUE,
    CUSTOM_BINARY_HEAP;

    public <T extends Prioritizable> NotificationQueue<T> createQueue() {
        return switch (this) {
            case FIFO -> new FifoQueue<>();
            case SORTED_LIST -> new SortedListQueue<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);
            case HEAP_PRIORITY_QUEUE -> new HeapPriorityQueue<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);
            case CUSTOM_BINARY_HEAP -> new CustomBinaryHeap<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);
        };
    }

    public static QueueStrategyType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Queue strategy must not be blank");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        return switch (normalized) {
            case "FIFO" -> FIFO;
            case "SORTED_LIST", "SORTEDLIST" -> SORTED_LIST;
            case "HEAP_PRIORITY_QUEUE", "PRIORITY_QUEUE", "HEAP" -> HEAP_PRIORITY_QUEUE;
            case "CUSTOM_BINARY_HEAP", "CUSTOM_HEAP", "BINARY_HEAP" -> CUSTOM_BINARY_HEAP;
            default -> throw new IllegalArgumentException(
                    "Unknown queue strategy '" + raw + "'. Supported: FIFO, SORTED_LIST, HEAP_PRIORITY_QUEUE, CUSTOM_BINARY_HEAP");
        };
    }
}
