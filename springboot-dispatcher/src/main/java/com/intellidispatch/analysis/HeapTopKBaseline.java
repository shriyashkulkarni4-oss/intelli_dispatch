package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Stage 6c Baseline: Bounded Min-Heap Top-K Selector in {@code O(n log K)} time and {@code O(K)} space.
 */
public class HeapTopKBaseline<T> implements TopKAlgorithm<T> {

    @Override
    public String name() {
        return "HEAP_TOPK_BASELINE";
    }

    /**
     * Maintains a bounded heap of size K containing the K highest-priority items seen so far.
     * Complexity: O(n log K) time, O(K) space.
     */
    @Override
    public List<T> selectTopK(List<T> items, int k, Comparator<? super T> highestPriorityFirst) {
        Objects.requireNonNull(items, "items must not be null");
        Objects.requireNonNull(highestPriorityFirst, "comparator must not be null");
        if (k <= 0 || items.isEmpty()) {
            return List.of();
        }
        if (k >= items.size()) {
            return new ArrayList<>(items);
        }

        // Weakest of the top-K sits at the root
        PriorityQueue<T> minHeap = new PriorityQueue<>(k, highestPriorityFirst.reversed());
        for (T item : items) {
            if (minHeap.size() < k) {
                minHeap.offer(item);
            } else if (highestPriorityFirst.compare(item, minHeap.peek()) < 0) {
                minHeap.poll();
                minHeap.offer(item);
            }
        }
        return new ArrayList<>(minHeap);
    }
}
