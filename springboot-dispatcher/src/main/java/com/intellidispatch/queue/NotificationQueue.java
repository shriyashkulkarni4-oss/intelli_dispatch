package com.intellidispatch.queue;

import java.util.Collection;
import java.util.List;

/**
 * Thread-safe queue abstraction for Stage 5 scheduling strategies.
 *
 * <p>All implementations reside in pure Java (no Spring, DB, or HTTP dependencies)
 * so micro-benchmarks isolate algorithmic cost from I/O.
 */
public interface NotificationQueue<T> {

    /**
     * Returns the strategy identifier (e.g. {@code FIFO}, {@code SORTED_LIST},
     * {@code HEAP_PRIORITY_QUEUE}, {@code CUSTOM_BINARY_HEAP}).
     */
    String strategyName();

    /**
     * Inserts one item into the queue.
     */
    void enqueue(T item);

    /**
     * Replaces queue contents by building from a bulk collection of {@code N} items.
     */
    void buildFrom(Collection<T> items);

    /**
     * Removes and returns the next item according to the queue's policy, or {@code null} if empty.
     */
    T dequeue();

    /**
     * Returns without removing the next item, or {@code null} if empty.
     */
    T peek();

    /**
     * Removes and returns up to {@code maxCount} items in scheduling order.
     */
    List<T> dequeueBatch(int maxCount);

    /**
     * Current number of queued items.
     */
    int size();

    /**
     * Returns {@code true} when the queue has no elements.
     */
    boolean isEmpty();

    /**
     * Removes all elements from the queue.
     */
    void clear();

    /**
     * Peak queue size observed since creation or last {@link #clear()}.
     */
    int maxObservedSize();
}
