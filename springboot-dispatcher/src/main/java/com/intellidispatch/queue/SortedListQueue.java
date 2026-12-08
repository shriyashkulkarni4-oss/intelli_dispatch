package com.intellidispatch.queue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe sorted-list priority queue backed by {@link ArrayList} (Unit I).
 *
 * <p>Paradigm: Sorted Array with Binary-Search Insertion. Stores elements in reverse of the
 * scheduling comparator so the highest-priority item sits at index {@code size - 1}.
 * <ul>
 *   <li>{@link #enqueue(Object)}: Binary search takes O(log N), followed by array shift:
 *       best case O(log N) (append at tail on ascending-priority arrival),
 *       average/worst case O(N) (shift on random/descending arrival; Theta(N^2) for N inserts).</li>
 *   <li>{@link #dequeue()}: O(1) worst-case time (removes tail element {@code size - 1}, no shift).</li>
 *   <li>{@link #peek()}: O(1) worst-case time.</li>
 *   <li>{@link #buildFrom(Collection)}: O(N log N) time (copy + TimSort).</li>
 * </ul>
 * Space complexity: O(N) for N queued elements.
 */
public class SortedListQueue<T> implements NotificationQueue<T> {

    private final List<T> list = new ArrayList<>();
    private final Comparator<? super T> ascendingTailFirst;
    private final ReentrantLock lock = new ReentrantLock();
    private int maxObservedSize = 0;

    public SortedListQueue(Comparator<? super T> highestPriorityFirst) {
        Objects.requireNonNull(highestPriorityFirst, "comparator must not be null");
        this.ascendingTailFirst = highestPriorityFirst.reversed();
    }

    @Override
    public String strategyName() {
        return "SORTED_LIST";
    }

    /**
     * Finds insertion index via binary search (O(log N)) and shifts trailing elements right (O(N) worst case).
     * Best case: O(log N) when inserted at the end; worst/average case: O(N).
     */
    @Override
    public void enqueue(T item) {
        Objects.requireNonNull(item, "item must not be null");
        lock.lock();
        try {
            int lo = 0;
            int hi = list.size();
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (ascendingTailFirst.compare(list.get(mid), item) <= 0) {
                    lo = mid + 1;
                } else {
                    hi = mid;
                }
            }
            list.add(lo, item);
            if (list.size() > maxObservedSize) {
                maxObservedSize = list.size();
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Replaces queue contents and sorts them in O(N log N) time.
     */
    @Override
    public void buildFrom(Collection<T> items) {
        Objects.requireNonNull(items, "items must not be null");
        lock.lock();
        try {
            list.clear();
            list.addAll(items);
            list.sort(ascendingTailFirst);
            if (list.size() > maxObservedSize) {
                maxObservedSize = list.size();
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes and returns the highest-priority element from the back of the list.
     * Complexity: O(1) worst-case time, O(1) space.
     */
    @Override
    public T dequeue() {
        lock.lock();
        try {
            if (list.isEmpty()) {
                return null;
            }
            return list.remove(list.size() - 1);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the highest-priority element at the back of the list without removing it.
     * Complexity: O(1) worst-case time, O(1) space.
     */
    @Override
    public T peek() {
        lock.lock();
        try {
            if (list.isEmpty()) {
                return null;
            }
            return list.get(list.size() - 1);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes up to {@code maxCount} highest-priority items in O(min(maxCount, N)) time.
     */
    @Override
    public List<T> dequeueBatch(int maxCount) {
        if (maxCount <= 0) {
            return List.of();
        }
        lock.lock();
        try {
            int count = Math.min(maxCount, list.size());
            List<T> batch = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                batch.add(list.remove(list.size() - 1));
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
            return list.size();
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
            return list.isEmpty();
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
            list.clear();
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
