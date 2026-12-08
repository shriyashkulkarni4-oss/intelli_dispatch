package com.intellidispatch.queue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe priority queue backed by {@link java.util.PriorityQueue} (Unit I).
 *
 * <p>Paradigm: Standard-Library Binary Heap.
 * <ul>
 *   <li>{@link #enqueue(Object)}: O(log N) worst-case time (O(1) best/average when new item stays at leaf).</li>
 *   <li>{@link #dequeue()}: O(log N) worst-case time (root removal + sift-down).</li>
 *   <li>{@link #peek()}: O(1) worst-case time (reads root).</li>
 *   <li>{@link #buildFrom(Collection)}: O(N log N) time when inserting into a comparator-backed
 *       {@link PriorityQueue} via {@code addAll} (unlike {@link CustomBinaryHeap#buildFrom(Collection)}
 *       which runs Floyd's O(N) bottom-up heapify).</li>
 * </ul>
 * Space complexity: O(N) for N queued elements.
 */
public class HeapPriorityQueue<T> implements NotificationQueue<T> {

    private final PriorityQueue<T> pq;
    private final ReentrantLock lock = new ReentrantLock();
    private int maxObservedSize = 0;

    public HeapPriorityQueue(Comparator<? super T> highestPriorityFirst) {
        Objects.requireNonNull(highestPriorityFirst, "comparator must not be null");
        this.pq = new PriorityQueue<>(16, highestPriorityFirst);
    }

    @Override
    public String strategyName() {
        return "HEAP_PRIORITY_QUEUE";
    }

    /**
     * Inserts an item into the heap.
     * Complexity: O(log N) worst-case time, O(1) best-case time, O(1) auxiliary space.
     */
    @Override
    public void enqueue(T item) {
        Objects.requireNonNull(item, "item must not be null");
        lock.lock();
        try {
            pq.offer(item);
            if (pq.size() > maxObservedSize) {
                maxObservedSize = pq.size();
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Replaces heap contents by inserting all {@code items}.
     * Complexity: O(N log N) time, O(N) space.
     */
    @Override
    public void buildFrom(Collection<T> items) {
        Objects.requireNonNull(items, "items must not be null");
        lock.lock();
        try {
            pq.clear();
            pq.addAll(items);
            if (pq.size() > maxObservedSize) {
                maxObservedSize = pq.size();
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes and returns the root (highest-priority item).
     * Complexity: O(log N) worst-case time, O(1) auxiliary space.
     */
    @Override
    public T dequeue() {
        lock.lock();
        try {
            return pq.poll();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Reads the root element without removing it.
     * Complexity: O(1) time, O(1) space.
     */
    @Override
    public T peek() {
        lock.lock();
        try {
            return pq.peek();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes up to {@code maxCount} items in O(k log N) time where {@code k = min(maxCount, N)}.
     */
    @Override
    public List<T> dequeueBatch(int maxCount) {
        if (maxCount <= 0) {
            return List.of();
        }
        lock.lock();
        try {
            int count = Math.min(maxCount, pq.size());
            List<T> batch = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                batch.add(pq.poll());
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
            return pq.size();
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
            return pq.isEmpty();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Complexity: O(N) time.
     */
    @Override
    public void clear() {
        lock.lock();
        try {
            pq.clear();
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
