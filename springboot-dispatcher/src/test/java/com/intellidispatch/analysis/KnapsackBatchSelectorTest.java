package com.intellidispatch.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class KnapsackBatchSelectorTest {

    @Test
    void dpBeatsGreedyRatioOnClassicKnapsackTrapAndMatchesBruteForce() {
        List<BatchSelector.BatchCandidate> trap = List.of(
                new BatchSelector.BatchCandidate(1, 60.0, 10), // ratio 6.0
                new BatchSelector.BatchCandidate(2, 100.0, 20), // ratio 5.0
                new BatchSelector.BatchCandidate(3, 120.0, 30)  // ratio 4.0
        );
        int budget = 50;

        KnapsackDpBatchSelector dp = new KnapsackDpBatchSelector();
        GreedyRatioBatchSelector greedy = new GreedyRatioBatchSelector();

        BatchSelector.BatchComparison cmp = BatchSelector.compareWithBaseline(dp, greedy, trap, budget);
        assertEquals(220.0, cmp.dpResult().totalValue(), 0.001);
        assertEquals(50, cmp.dpResult().totalCostMs());
        assertEquals(160.0, cmp.greedyResult().totalValue(), 0.001);
        assertEquals(60.0, cmp.optimalityGap(), 0.001);
        assertTrue(cmp.optimalityGapPercent() > 25.0);
    }

    @Test
    void dpMatchesExactBruteForceAcrossRandomSmallInstances() {
        KnapsackDpBatchSelector dp = new KnapsackDpBatchSelector();
        Random rng = new Random(55L);

        for (int trial = 0; trial < 25; trial++) {
            int n = 1 + (trial % 10);
            int budget = 20 + rng.nextInt(80);
            List<BatchSelector.BatchCandidate> items = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                items.add(new BatchSelector.BatchCandidate(i + 1L, 10 + rng.nextInt(91), 5 + rng.nextInt(35)));
            }

            var dpRes = dp.selectBatch(items, budget);
            double bruteBest = bruteForceOptimal(items, budget);
            assertEquals(bruteBest, dpRes.totalValue(), 0.0001);
            assertTrue(dpRes.totalCostMs() <= budget);
        }
    }

    private static double bruteForceOptimal(List<BatchSelector.BatchCandidate> items, int budget) {
        int n = items.size();
        double best = 0.0;
        for (int mask = 0; mask < (1 << n); mask++) {
            int cost = 0;
            double val = 0.0;
            for (int i = 0; i < n; i++) {
                if ((mask & (1 << i)) != 0) {
                    cost += items.get(i).costMs();
                    val += items.get(i).value();
                }
            }
            if (cost <= budget && val > best) {
                best = val;
            }
        }
        return best;
    }
}
