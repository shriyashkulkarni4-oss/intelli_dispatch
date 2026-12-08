package com.intellidispatch.queue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe hand-written array-backed Binary Heap priority queue (Unit I).
 *
 * <p>Paradigm: Implicit Array Binary Heap with Floyd's Bottom-Up {@code buildHeap}.
 * For an array index {@code i}: parent is {@code (i - 1) / 2}, left child is {@code 2*i + 1},
 * and right child is {@code 2*i + 2}. Root {@code heap[0]} holds the highest-priority item
 * (minimum under {@code highestPriorityFirst}).
 * <ul>
 *   <li>{@link #enqueue(Object)} ({@code siftUp}):
 *       Best case O(1) (stays at leaf), average/worst case O(log N) comparisons along root-to-leaf path.</li>
 *   <li>{@link #dequeue()} ({@code siftDown}):
 *       O(log N) worst-case time (replaces root with last leaf and sifts down <= floor(log2 N) levels).</li>
 *   <li>{@link #peek()}: O(1) worst-case time (reads {@code heap[0]}).</li>
 *   <li>{@link #buildFrom(Collection)} (Floyd's {@code buildHeap}):
 *       Copies N items in O(N) and runs {@code siftDown} from {@code (N/2)-1} down to {@code 0}.
 *       Total work: sum_{h=1}^{floor(log2 N)} ceil(N / 2^(h+1)) * O(h) = O(N).</li>
 * </ul>
 * Space complexity: O(N) for N queued elements; O(1) auxiliary space per operation.
 */
public class CustomBinaryHeap<T> implements NotificationQueue<T> {

    private static final int DEFAULT_CAPACITY = 16;

    private Object[] heap;
    private int size;
    private int maxObservedSize;
    private final Comparator<? super T> comparator;
    private final ReentrantLock lock = new ReentrantLock();

    public CustomBinaryHeap(Comparator<? super T> highestPriorityFirst) {
        Objects.requireNonNull(highestPriorityFirst, "comparator must not be null");
        this.comparator = highestPriorityFirst;
        this.heap = new Object[DEFAULT_CAPACITY];
        this.size = 0;
        this.maxObservedSize = 0;
    }

    @Override
    public String strategyName() {
        return "CUSTOM_BINARY_HEAP";
    }

    /**
     * Inserts an element at the end of the array and restores the heap invariant via {@link #siftUp(int)}.
     * Complexity: O(log N) worst-case time, O(1) best-case time, O(1) amortized auxiliary space.
     */
    @Override
    public void enqueue(T item) {
        Objects.requireNonNull(item, "item must not be null");
        lock.lock();
        try {
            ensureCapacity(size + 1);
            heap[size] = item;
            siftUp(size);
            size++;
            if (size > maxObservedSize) {
                maxObservedSize = size;
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Builds the heap from {@code N} items in linear {@code O(N)} time using Floyd's bottom-up heapify.
     * Complexity: O(N) time, O(N) space.
     */
    @Override
    public void buildFrom(Collection<T> items) {
        Objects.requireNonNull(items, "items must not be null");
        lock.lock();
        try {
            int n = items.size();
            if (n > heap.length) {
                heap = new Object[Math.max(DEFAULT_CAPACITY, n)];
            } else {
                Arrays.fill(heap, null);
            }
            int idx = 0;
            for (T item : items) {
                Objects.requireNonNull(item, "item must not be null");
                heap[idx++] = item;
            }
            size = n;
            for (int i = (size >>> 1) - 1; i >= 0; i--) {
                siftDown(i);
            }
            if (size > maxObservedSize) {
                maxObservedSize = size;
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes and returns the root (highest-priority item), moving the last leaf to index 0
     * and restoring the heap invariant via {@link #siftDown(int)}.
     * Complexity: O(log N) worst-case time, O(1) auxiliary space.
     */
    @Override
    @SuppressWarnings("unchecked")
    public T dequeue() {
        lock.lock();
        try {
            if (size == 0) {
                return null;
            }
            T root = (T) heap[0];
            int lastIndex = --size;
            T last = (T) heap[lastIndex];
            heap[lastIndex] = null;
            if (size > 0) {
                heap[0] = last;
                siftDown(0);
            }
            return root;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the root element without removing it.
     * Complexity: O(1) time, O(1) space.
     */
    @Override
    @SuppressWarnings("unchecked")
    public T peek() {
        lock.lock();
        try {
            return size == 0 ? null : (T) heap[0];
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes up to {@code maxCount} highest-priority items in {@code O(k log N)} time
     * where {@code k = min(maxCount, N)}.
     */
    @Override
    public List<T> dequeueBatch(int maxCount) {
        if (maxCount <= 0) {
            return List.of();
        }
        lock.lock();
        try {
            int count = Math.min(maxCount, size);
            List<T> batch = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                batch.add(dequeueUnsafe());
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
            return size;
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
            return size == 0;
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
            Arrays.fill(heap, 0, size, null);
            size = 0;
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

    /**
     * Moves the element at {@code index} up toward the root until the heap property holds.
     * Complexity: O(log N) worst case, O(1) best case.
     */
    @SuppressWarnings("unchecked")
    private void siftUp(int index) {
        T target = (T) heap[index];
        int cur = index;
        while (cur > 0) {
            int parent = (cur - 1) >>> 1;
            T parentVal = (T) heap[parent];
            if (comparator.compare(target, parentVal) >= 0) {
                break;
            }
            heap[cur] = parentVal;
            cur = parent;
        }
        heap[cur] = target;
    }

    /**
     * Moves the element at {@code index} down toward a leaf until the heap property holds.
     * Complexity: O(log N) worst case, O(1) best case.
     */
    @SuppressWarnings("unchecked")
    private void siftDown(int index) {
        T target = (T) heap[index];
        int half = size >>> 1;
        int cur = index;
        while (cur < half) {
            int child = (cur << 1) + 1;
            T bestChild = (T) heap[child];
            int right = child + 1;
            if (right < size) {
                T rightVal = (T) heap[right];
                if (comparator.compare(rightVal, bestChild) < 0) {
                    child = right;
                    bestChild = rightVal;
                }
            }
            if (comparator.compare(target, bestChild) <= 0) {
                break;
            }
            heap[cur] = bestChild;
            cur = child;
        }
        heap[cur] = target;
    }

    @SuppressWarnings("unchecked")
    private T dequeueUnsafe() {
        if (size == 0) {
            return null;
        }
        T root = (T) heap[0];
        int lastIndex = --size;
        T last = (T) heap[lastIndex];
        heap[lastIndex] = null;
        if (size > 0) {
            heap[0] = last;
            siftDown(0);
        }
        return root;
    }

    private void ensureCapacity(int minCapacity) {
        if (minCapacity <= heap.length) {
            return;
        }
        int newCapacity = Math.max(minCapacity, heap.length * 2);
        heap = Arrays.copyOf(heap, newCapacity);
    }

    /**
     * Package-private invariant check for unit tests: verifies every parent {@code <=} its children.
     */
    @SuppressWarnings("unchecked")
    boolean isValidHeapInvariant() {
        lock.lock();
        try {
            for (int i = 0; i < (size >>> 1); i++) {
                T parent = (T) heap[i];
                int left = (i << 1) + 1;
                int right = left + 1;
                if (left < size && comparator.compare(parent, (T) heap[left]) > 0) {
                    return false;
                }
                if (right < size && comparator.compare(parent, (T) heap[right]) > 0) {
                    return false;
                }
            }
            return true;
        } finally {
            lock.unlock();
        }
    }
}
