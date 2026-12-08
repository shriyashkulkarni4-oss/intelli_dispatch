package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Stage 6c: Divide-and-Conquer Randomized Quickselect for Top-K Urgent Items (Unit II).
 *
 * <p>Paradigm: Divide and Conquer (3-way randomized Quickselect, iterative to avoid stack overflow on large N).
 *
 * <p>Recurrence &amp; Complexity:
 * <ul>
 *   <li>Expected case: {@code T(n) = T(3n/4) + Theta(n) => O(n)} expected time (3-way partitioning also
 *       handles heavy priority ties in linear expected time).</li>
 *   <li>Worst case (adversarial pivots): {@code O(n^2)} time.</li>
 *   <li>Space: {@code O(n)} array copy of input references, {@code O(1)} stack space (iterative).</li>
 * </ul>
 */
public class QuickselectTopK<T> implements TopKAlgorithm<T> {

    private final Random random;

    public QuickselectTopK() {
        this(new Random(42L));
    }

    public QuickselectTopK(Random random) {
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    @Override
    public String name() {
        return "RANDOMIZED_QUICKSELECT_TOPK";
    }

    /**
     * Selects the top {@code k} elements according to {@code highestPriorityFirst} in expected O(n) time.
     * Note: returned list contains the exact top-K items (unordered for O(n) complexity).
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<T> selectTopK(List<T> items, int k, Comparator<? super T> highestPriorityFirst) {
        Objects.requireNonNull(items, "items must not be null");
        Objects.requireNonNull(highestPriorityFirst, "comparator must not be null");
        if (k <= 0 || items.isEmpty()) {
            return List.of();
        }
        int n = items.size();
        if (k >= n) {
            return new ArrayList<>(items);
        }

        T[] arr = (T[]) items.toArray();
        int targetIndex = k - 1;
        int left = 0;
        int right = n - 1;

        while (left < right) {
            int pivotIdx = left + random.nextInt(right - left + 1);
            T pivot = arr[pivotIdx];

            // 3-way Dutch National Flag partition: [left..lt-1] < pivot, [lt..gt] == pivot, [gt+1..right] > pivot
            int lt = left;
            int i = left;
            int gt = right;
            while (i <= gt) {
                int cmp = highestPriorityFirst.compare(arr[i], pivot);
                if (cmp < 0) {
                    swap(arr, lt++, i++);
                } else if (cmp > 0) {
                    swap(arr, i, gt--);
                } else {
                    i++;
                }
            }

            if (targetIndex < lt) {
                right = lt - 1;
            } else if (targetIndex > gt) {
                left = gt + 1;
            } else {
                break;
            }
        }

        List<T> result = new ArrayList<>(k);
        for (int i = 0; i < k; i++) {
            result.add(arr[i]);
        }
        return result;
    }

    private static <T> void swap(T[] arr, int a, int b) {
        if (a != b) {
            T tmp = arr[a];
            arr[a] = arr[b];
            arr[b] = tmp;
        }
    }
}
