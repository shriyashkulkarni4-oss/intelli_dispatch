package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Stage 9 Baseline: Greedy Value-to-Cost Ratio Batch Selector.
 *
 * <p>Sorts candidates by {@code value / costMs} descending and adds items while budget allows.
 * Complexity: {@code O(n log n)} time, {@code O(n)} space. Does not guarantee 0/1 optimality.
 */
public class GreedyRatioBatchSelector implements BatchSelector {

    @Override
    public String name() {
        return "GREEDY_RATIO_KNAPSACK";
    }

    @Override
    public BatchSelectionResult selectBatch(List<BatchCandidate> candidates, int budgetMs) {
        Objects.requireNonNull(candidates, "candidates must not be null");
        long start = System.nanoTime();
        if (candidates.isEmpty() || budgetMs <= 0) {
            return new BatchSelectionResult(name(), List.of(), 0.0, 0, System.nanoTime() - start);
        }

        List<BatchCandidate> sorted = new ArrayList<>(candidates);
        sorted.sort(Comparator.comparingDouble((BatchCandidate c) ->
                c.costMs() <= 0 ? Double.MAX_VALUE : c.value() / c.costMs()).reversed()
                .thenComparing(Comparator.comparingDouble(BatchCandidate::value).reversed()));

        List<BatchCandidate> selected = new ArrayList<>();
        int usedCost = 0;
        double totalValue = 0.0;
        for (BatchCandidate c : sorted) {
            int w = Math.max(0, c.costMs());
            if (usedCost + w <= budgetMs) {
                selected.add(c);
                usedCost += w;
                totalValue += c.value();
            }
        }
        return new BatchSelectionResult(name(), selected, totalValue, usedCost, System.nanoTime() - start);
    }
}
