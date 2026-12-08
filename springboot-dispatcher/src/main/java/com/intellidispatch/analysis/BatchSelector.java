package com.intellidispatch.analysis;

import java.util.List;

/**
 * Interface for Stage 9 time-budgeted batch selection (Unit III, Dynamic Programming).
 */
public interface BatchSelector {

    record BatchCandidate(long id, double value, int costMs) {
    }

    record BatchSelectionResult(
            String algorithm,
            List<BatchCandidate> selected,
            double totalValue,
            int totalCostMs,
            long elapsedNanos
    ) {
    }

    record BatchComparison(
            BatchSelectionResult dpResult,
            BatchSelectionResult greedyResult,
            double optimalityGap,
            double optimalityGapPercent
    ) {
    }

    String name();

    BatchSelectionResult selectBatch(List<BatchCandidate> candidates, int budgetMs);

    static BatchComparison compareWithBaseline(
            BatchSelector dp,
            BatchSelector greedy,
            List<BatchCandidate> candidates,
            int budgetMs) {
        BatchSelectionResult dpRes = dp.selectBatch(candidates, budgetMs);
        BatchSelectionResult greedyRes = greedy.selectBatch(candidates, budgetMs);
        double gap = Math.max(0.0, dpRes.totalValue() - greedyRes.totalValue());
        double gapPct = dpRes.totalValue() > 0.0 ? (gap / dpRes.totalValue()) * 100.0 : 0.0;
        return new BatchComparison(dpRes, greedyRes, gap, gapPct);
    }
}
