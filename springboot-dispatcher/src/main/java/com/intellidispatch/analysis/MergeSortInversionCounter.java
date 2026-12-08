package com.intellidispatch.analysis;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Stage 6b: Divide-and-Conquer Priority Inversion Counter (Unit II).
 *
 * <p>Paradigm: Divide and Conquer (augmented merge sort).
 *
 * <p>Problem: Given notifications in FIFO arrival order, count pairs {@code (i, j)} with
 * {@code i < j} where {@code arr[j]} has strictly higher priority than {@code arr[i]}
 * ({@code cmp.compare(arr[i], arr[j]) > 0}). This measures how much priority scheduling
 * reorders the backlog relative to FIFO.
 *
 * <p>Recurrence &amp; Complexity:
 * {@code T(n) = 2T(n/2) + Theta(n) = Theta(n log n)} time by Master Theorem Case 2;
 * {@code O(n)} auxiliary space.
 */
public class MergeSortInversionCounter<T> implements InversionCountStrategy<T> {

    @Override
    public String name() {
        return "MERGE_SORT_INVERSION_COUNTER";
    }

    @Override
    @SuppressWarnings("unchecked")
    public long countInversions(List<T> arrivalOrderedItems, Comparator<? super T> highestPriorityFirst) {
        Objects.requireNonNull(arrivalOrderedItems, "items must not be null");
        Objects.requireNonNull(highestPriorityFirst, "comparator must not be null");
        int n = arrivalOrderedItems.size();
        if (n <= 1) {
            return 0L;
        }
        T[] arr = (T[]) arrivalOrderedItems.toArray();
        T[] aux = (T[]) new Object[n];
        return sortAndCount(arr, aux, 0, n - 1, highestPriorityFirst);
    }

    private long sortAndCount(T[] arr, T[] aux, int left, int right, Comparator<? super T> cmp) {
        if (left >= right) {
            return 0L;
        }
        int mid = left + ((right - left) >>> 1);
        long count = 0L;
        count += sortAndCount(arr, aux, left, mid, cmp);
        count += sortAndCount(arr, aux, mid + 1, right, cmp);
        count += mergeAndCount(arr, aux, left, mid, right, cmp);
        return count;
    }

    private long mergeAndCount(T[] arr, T[] aux, int left, int mid, int right, Comparator<? super T> cmp) {
        System.arraycopy(arr, left, aux, left, right - left + 1);
        int i = left;
        int j = mid + 1;
        int k = left;
        long splitInversions = 0L;

        while (i <= mid && j <= right) {
            if (cmp.compare(aux[i], aux[j]) <= 0) {
                arr[k++] = aux[i++];
            } else {
                // aux[j] precedes all remaining aux[i..mid]
                arr[k++] = aux[j++];
                splitInversions += (mid - i + 1);
            }
        }
        while (i <= mid) {
            arr[k++] = aux[i++];
        }
        while (j <= right) {
            arr[k++] = aux[j++];
        }
        return splitInversions;
    }
}
