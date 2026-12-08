package com.intellidispatch.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BacklogAnalysisTest {

    @Test
    void mergeSortBulkMatchesHeapInsertBaselineAcrossWorkloads() {
        MergeSortBulk<AnalysisItem> mergeSort = new MergeSortBulk<>();
        HeapBulkBaseline<AnalysisItem> heapBaseline = new HeapBulkBaseline<>();

        List<AnalysisItem> items = randomItems(400, 101L, false);
        List<AnalysisItem> sortedByMerge = mergeSort.sort(items, AnalysisItem.BY_PRIORITY_DESC);
        List<AnalysisItem> sortedByHeap = heapBaseline.sort(items, AnalysisItem.BY_PRIORITY_DESC);

        assertEquals(sortedByHeap, sortedByMerge);
        for (int i = 1; i < sortedByMerge.size(); i++) {
            assertTrue(AnalysisItem.BY_PRIORITY_DESC.compare(sortedByMerge.get(i - 1), sortedByMerge.get(i)) <= 0);
        }

        // Floyd buildHeap baseline builds valid heap root == highest priority
        var heap = heapBaseline.buildHeapOnly(items, AnalysisItem.BY_PRIORITY_DESC);
        assertEquals(sortedByMerge.get(0), heap.peek());
    }

    @Test
    void inversionCounterMatchesBruteForceOnRandomAndOrderedInputs() {
        MergeSortInversionCounter<AnalysisItem> dcCounter = new MergeSortInversionCounter<>();
        BruteForceInversionCounter<AnalysisItem> bruteForce = new BruteForceInversionCounter<>();

        // Descending arrival order (worst-case FIFO order: lowest priority arrived first) -> n*(n-1)/2 inversions
        Instant t0 = Instant.ofEpochSecond(1_700_000_000L);
        List<AnalysisItem> worstFifo = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            worstFifo.add(new AnalysisItem(i + 1, i * 2.0, t0.plusSeconds(i)));
        }
        long expectedMax = 50L * 49L / 2L;
        assertEquals(expectedMax, bruteForce.countInversions(worstFifo, AnalysisItem.BY_PRIORITY_DESC));
        assertEquals(expectedMax, dcCounter.countInversions(worstFifo, AnalysisItem.BY_PRIORITY_DESC));

        // Random + duplicate-heavy workloads
        List<AnalysisItem> random = randomItems(250, 77L, true);
        assertEquals(
                bruteForce.countInversions(random, AnalysisItem.BY_PRIORITY_DESC),
                dcCounter.countInversions(random, AnalysisItem.BY_PRIORITY_DESC));
    }

    @Test
    void quickselectTopKMatchesHeapTopKBaselineIncludingHeavyDuplicates() {
        QuickselectTopK<AnalysisItem> quickselect = new QuickselectTopK<>(new Random(7L));
        HeapTopKBaseline<AnalysisItem> heapTopK = new HeapTopKBaseline<>();

        List<AnalysisItem> clustered = randomItems(500, 33L, true);
        for (int k : new int[]{0, 1, 10, 50, 500, 600}) {
            Set<AnalysisItem> qsSet = new HashSet<>(quickselect.selectTopK(clustered, k, AnalysisItem.BY_PRIORITY_DESC));
            Set<AnalysisItem> heapSet = new HashSet<>(heapTopK.selectTopK(clustered, k, AnalysisItem.BY_PRIORITY_DESC));
            assertEquals(heapSet, qsSet, "Top-K mismatch for k=" + k);
        }
    }

    private static List<AnalysisItem> randomItems(int n, long seed, boolean clustered) {
        Random rng = new Random(seed);
        Instant t0 = Instant.ofEpochSecond(1_700_000_000L);
        List<AnalysisItem> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double score = clustered ? (rng.nextInt(5) * 20.0) : Math.round(rng.nextDouble() * 1000.0) / 10.0;
            list.add(new AnalysisItem(i + 1L, score, t0.plusMillis(rng.nextInt(300))));
        }
        return list;
    }
}
