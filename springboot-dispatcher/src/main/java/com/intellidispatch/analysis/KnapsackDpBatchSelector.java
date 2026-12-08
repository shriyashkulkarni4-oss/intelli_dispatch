package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Stage 9: 0/1 Knapsack Dynamic Programming Batch Selector (Unit III, Dynamic Programming).
 *
 * <p>Paradigm: Dynamic Programming (bottom-up 0/1 Knapsack).
 *
 * <p>Problem: Given {@code n} notifications where item {@code i} has priority value {@code v_i}
 * and processing cost {@code w_i > 0} ms, and a cycle time budget {@code T} ms, choose a subset
 * {@code S} maximizing {@code sum_{i in S} v_i} subject to {@code sum_{i in S} w_i <= T}.
 *
 * <p>Recurrence:
 * {@code dp[i][t] = max(dp[i-1][t], v_i + dp[i-1][t - w_i])} for {@code t >= w_i},
 * else {@code dp[i-1][t]}.
 *
 * <p>Complexity:
 * <ul>
 *   <li>Time: {@code O(n * T)} nested loop over items and budget capacities, plus {@code O(n)} reconstruction.</li>
 *   <li>Space: {@code O(T)} DP value row + {@code O(n * T)} boolean choice table for reconstruction.</li>
 * </ul>
 */
public class KnapsackDpBatchSelector implements BatchSelector {

    private static final long MAX_TABLE_CELLS = 50_000_000L;

    @Override
    public String name() {
        return "KNAPSACK_01_DP";
    }

    @Override
    public BatchSelectionResult selectBatch(List<BatchCandidate> candidates, int budgetMs) {
        Objects.requireNonNull(candidates, "candidates must not be null");
        long start = System.nanoTime();
        int n = candidates.size();
        if (n == 0 || budgetMs <= 0) {
            return new BatchSelectionResult(name(), List.of(), 0.0, 0, System.nanoTime() - start);
        }
        long tableCells = (long) n * (budgetMs + 1L);
        if (tableCells > MAX_TABLE_CELLS) {
            throw new IllegalArgumentException("Knapsack DP table size n*(T+1)=" + tableCells + " exceeds safety limit");
        }

        double[] dp = new double[budgetMs + 1];
        boolean[][] keep = new boolean[n][budgetMs + 1];

        for (int i = 0; i < n; i++) {
            BatchCandidate item = candidates.get(i);
            int w = item.costMs();
            double v = item.value();
            if (w <= 0) {
                // Zero-cost positive-value item is always beneficial
                if (v > 0) {
                    for (int t = 0; t <= budgetMs; t++) {
                        dp[t] += v;
                        keep[i][t] = true;
                    }
                }
                continue;
            }
            if (w > budgetMs) {
                continue;
            }
            for (int t = budgetMs; t >= w; t--) {
                double takeVal = dp[t - w] + v;
                if (takeVal > dp[t]) {
                    dp[t] = takeVal;
                    keep[i][t] = true;
                }
            }
        }

        List<BatchCandidate> selected = new ArrayList<>();
        int remBudget = budgetMs;
        int totalCost = 0;
        double totalValue = 0.0;

        for (int i = n - 1; i >= 0; i--) {
            if (keep[i][remBudget]) {
                BatchCandidate item = candidates.get(i);
                selected.add(item);
                int w = Math.max(0, item.costMs());
                remBudget -= w;
                totalCost += w;
                totalValue += item.value();
            }
        }
        Collections.reverse(selected);

        return new BatchSelectionResult(name(), selected, totalValue, totalCost, System.nanoTime() - start);
    }
}
