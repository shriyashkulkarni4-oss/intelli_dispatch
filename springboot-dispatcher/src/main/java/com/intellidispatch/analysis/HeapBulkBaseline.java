package com.intellidispatch.analysis;

import com.intellidispatch.queue.CustomBinaryHeap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Stage 6a Baselines for comparison against {@link MergeSortBulk}:
 * <ol>
 *   <li>{@link #sort(List, Comparator)}: n sequential heap inserts ({@code O(n log n)}) followed by
 *       n extractions ({@code O(n log n)}).</li>
 *   <li>{@link #buildHeapOnly(List, Comparator)}: Floyd's bottom-up {@code buildHeap} in {@code O(n)}
 *       (produces a valid heap rather than a fully sorted array).</li>
 * </ol>
 */
public class HeapBulkBaseline<T> implements BulkSorter<T> {

    @Override
    public String name() {
        return "HEAP_N_INSERTS_BASELINE";
    }

    /**
     * Sorts by performing N sequential {@code enqueue} calls and N {@code dequeue} calls.
     * Complexity: O(n log n) time, O(n) space.
     */
    @Override
    public List<T> sort(List<T> items, Comparator<? super T> comparator) {
        Objects.requireNonNull(items, "items must not be null");
        Objects.requireNonNull(comparator, "comparator must not be null");
        CustomBinaryHeap<T> heap = new CustomBinaryHeap<>(comparator);
        for (T item : items) {
            heap.enqueue(item);
        }
        List<T> sorted = new ArrayList<>(items.size());
        while (!heap.isEmpty()) {
            sorted.add(heap.dequeue());
        }
        return sorted;
    }

    /**
     * Builds a heap via Floyd's {@code buildHeap} in O(n) time without fully draining to sorted order.
     */
    public CustomBinaryHeap<T> buildHeapOnly(List<T> items, Comparator<? super T> comparator) {
        Objects.requireNonNull(items, "items must not be null");
        Objects.requireNonNull(comparator, "comparator must not be null");
        CustomBinaryHeap<T> heap = new CustomBinaryHeap<>(comparator);
        heap.buildFrom(items);
        return heap;
    }
}
