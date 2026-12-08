package com.intellidispatch.queue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe FIFO baseline queue backed by {@link ArrayDeque} (Unit I).
 *
 * <p>Paradigm: Linear FIFO Queue (ignores priority; processes strictly in arrival order).
 * <ul>
 *   <li>{@link #enqueue(Object)}: O(1) amortized time, O(1) auxiliary space (O(N) on array resize).</li>
 *   <li>{@link #dequeue()}: O(1) worst-case time, O(1) space.</li>
 *   <li>{@link #peek()}: O(1) worst-case time, O(1) space.</li>
 *   <li>{@link #buildFrom(Collection)}: O(N) time to copy N items into the deque.</li>
 *   <li>{@link #size()}, {@link #isEmpty()}, {@link #clear()}: O(1) / O(N) time.</li>
 * </ul>
 * Space complexity: O(N) for N queued elements.
 */
public class FifoQueue<T> implements NotificationQueue<T> {

    private final Deque<T> deque = new ArrayDeque<>();
    private final ReentrantLock lock = new ReentrantLock();
    private int maxObservedSize = 0;

    @Override
    public String strategyName() {
        return "FIFO";
    }

    /**
     * Appends an item to the tail of the deque.
     * Complexity: O(1) amortized time, O(1) auxiliary space.
     */
    @Override
    public void enqueue(T item) {
        Objects.requireNonNull(item, "item must not be null");
        lock.lock();
        try {
            deque.addLast(item);
            if (deque.size() > maxObservedSize) {
                maxObservedSize = deque.size();
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Replaces queue contents with {@code items} in iteration order.
     * Complexity: O(N) time, O(N) space.
     */
    @Override
    public void buildFrom(Collection<T> items) {
        Objects.requireNonNull(items, "items must not be null");
        lock.lock();
        try {
            deque.clear();
            deque.addAll(items);
            if (deque.size() > maxObservedSize) {
                maxObservedSize = deque.size();
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes and returns the oldest item at the head of the deque.
     * Complexity: O(1) time, O(1) space.
     */
    @Override
    public T dequeue() {
        lock.lock();
        try {
            return deque.pollFirst();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Inspects the oldest item without removing it.
     * Complexity: O(1) time, O(1) space.
     */
    @Override
    public T peek() {
        lock.lock();
        try {
            return deque.peekFirst();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes up to {@code maxCount} items from the head in O(min(maxCount, N)) time.
     */
    @Override
    public List<T> dequeueBatch(int maxCount) {
        if (maxCount <= 0) {
            return List.of();
        }
        lock.lock();
        try {
            int count = Math.min(maxCount, deque.size());
            List<T> batch = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                batch.add(deque.pollFirst());
            }
            return batch;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Complexity: O(1) time.
     */
    @Override
    public int size() {
        lock.lock();
        try {
            return deque.size();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Complexity: O(1) time.
     */
    @Override
    public boolean isEmpty() {
        lock.lock();
        try {
            return deque.isEmpty();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Complexity: O(N) time to null array references.
     */
    @Override
    public void clear() {
        lock.lock();
        try {
            deque.clear();
            maxObservedSize = 0;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public int maxObservedSize() {
        lock.lock();
        try {
            return maxObservedSize;
        } finally {
            lock.unlock();
        }
    }
}
