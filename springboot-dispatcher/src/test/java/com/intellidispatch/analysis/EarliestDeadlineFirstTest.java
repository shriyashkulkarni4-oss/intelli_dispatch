package com.intellidispatch.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class EarliestDeadlineFirstTest {

    @Test
    void matchesBruteForceOptimalMaxLatenessOnSmallInputs() {
        EarliestDeadlineFirst edf = new EarliestDeadlineFirst();
        BruteForceDeadlineScheduler bruteForce = new BruteForceDeadlineScheduler();
        Random rng = new Random(1234L);

        for (int trial = 0; trial < 30; trial++) {
            int n = 1 + (trial % 7); // sizes 1..7 (7! = 5040 permutations)
            List<DeadlineScheduler.DeadlineJob> jobs = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                long proc = 5 + rng.nextInt(40);
                long deadline = 10 + rng.nextInt(120);
                double prio = rng.nextInt(100);
                jobs.add(new DeadlineScheduler.DeadlineJob(i + 1L, proc, deadline, prio));
            }

            var edfResult = edf.schedule(jobs);
            var bruteResult = bruteForce.schedule(jobs);

            assertEquals(bruteResult.maxLatenessMs(), edfResult.maxLatenessMs(),
                    "EDF failed to match brute-force optimal maxLateness on trial " + trial);
        }
    }
}
