package com.intellidispatch.analysis;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Stage 6b Baseline: Brute-force pairwise inversion counter in {@code O(n^2)} time and {@code O(1)} space.
 */
public class BruteForceInversionCounter<T> implements InversionCountStrategy<T> {

    @Override
    public String name() {
        return "BRUTE_FORCE_INVERSION_COUNTER";
    }

    /**
     * Nested loop checks every pair (i, j) with i < j.
     * Complexity: Theta(n^2) time, O(1) space.
     */
    @Override
    public long countInversions(List<T> arrivalOrderedItems, Comparator<? super T> highestPriorityFirst) {
        Objects.requireNonNull(arrivalOrderedItems, "items must not be null");
        Objects.requireNonNull(highestPriorityFirst, "comparator must not be null");
        long inversions = 0L;
        int n = arrivalOrderedItems.size();
        for (int i = 0; i < n; i++) {
            T left = arrivalOrderedItems.get(i);
            for (int j = i + 1; j < n; j++) {
                if (highestPriorityFirst.compare(left, arrivalOrderedItems.get(j)) > 0) {
                    inversions++;
                }
            }
        }
        return inversions;
    }
}
