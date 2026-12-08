package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Stage 6a: Divide-and-Conquer Bulk Merge Sort (Unit II).
 *
 * <p>Paradigm: Divide and Conquer (stable top-down merge sort using a single shared auxiliary array).
 *
 * <p>Recurrence &amp; Master Theorem Analysis:
 * <ul>
 *   <li>Divide: split array of size {@code n} into two subarrays of size {@code n/2} in O(1).</li>
 *   <li>Conquer: recursively sort both halves in {@code 2T(n/2)}.</li>
 *   <li>Combine: linear two-pointer merge in {@code Theta(n)}.</li>
 *   <li>Recurrence: {@code T(n) = 2T(n/2) + Theta(n)}.</li>
 *   <li>Master Theorem (a = 2, b = 2, f(n) = Theta(n)): since {@code n^(log_2 2) = n} matches
 *       {@code f(n)} (Case 2), {@code T(n) = Theta(n log n)} across best, average, and worst cases.</li>
 * </ul>
 * Space complexity: {@code O(n)} auxiliary buffer + {@code O(log n)} recursion stack.
 */
public class MergeSortBulk<T> implements BulkSorter<T> {

    @Override
    public String name() {
        return "MERGE_SORT_BULK";
    }

    /**
     * Returns a new sorted list leaving the input list unmodified.
     * Complexity: Theta(n log n) time, O(n) space.
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<T> sort(List<T> items, Comparator<? super T> comparator) {
        Objects.requireNonNull(items, "items must not be null");
        Objects.requireNonNull(comparator, "comparator must not be null");
        if (items.size() <= 1) {
            return new ArrayList<>(items);
        }
        T[] arr = (T[]) items.toArray();
        T[] aux = (T[]) new Object[arr.length];
        mergeSort(arr, aux, 0, arr.length - 1, comparator);
        return new ArrayList<>(Arrays.asList(arr));
    }

    private void mergeSort(T[] arr, T[] aux, int left, int right, Comparator<? super T> cmp) {
        if (left >= right) {
            return;
        }
        int mid = left + ((right - left) >>> 1);
        mergeSort(arr, aux, left, mid, cmp);
        mergeSort(arr, aux, mid + 1, right, cmp);
        // Fast check: if already ordered across boundary, skip merge pass (still O(n log n) worst case)
        if (cmp.compare(arr[mid], arr[mid + 1]) <= 0) {
            return;
        }
        merge(arr, aux, left, mid, right, cmp);
    }

    private void merge(T[] arr, T[] aux, int left, int mid, int right, Comparator<? super T> cmp) {
        System.arraycopy(arr, left, aux, left, right - left + 1);
        int i = left;
        int j = mid + 1;
        int k = left;
        while (i <= mid && j <= right) {
            // <= preserves stability
            if (cmp.compare(aux[i], aux[j]) <= 0) {
                arr[k++] = aux[i++];
            } else {
                arr[k++] = aux[j++];
            }
        }
        while (i <= mid) {
            arr[k++] = aux[i++];
        }
        while (j <= right) {
            arr[k++] = aux[j++];
        }
    }
}
