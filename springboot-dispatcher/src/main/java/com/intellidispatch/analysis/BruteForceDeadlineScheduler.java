package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Stage 7 Baseline: Brute-force permutation search minimizing {@code L_max} on small inputs
 * ({@code n <= 9}) in {@code O(n * n!)} time to verify EDF optimality empirically.
 */
public class BruteForceDeadlineScheduler implements DeadlineScheduler {

    private static final int MAX_BRUTE_FORCE_N = 9;

    @Override
    public String name() {
        return "BRUTE_FORCE_DEADLINE";
    }

    @Override
    public DeadlineScheduleResult schedule(List<DeadlineJob> jobs) {
        Objects.requireNonNull(jobs, "jobs must not be null");
        if (jobs.isEmpty()) {
            return DeadlineScheduler.evaluate(List.of());
        }
        if (jobs.size() > MAX_BRUTE_FORCE_N) {
            throw new IllegalArgumentException("Brute-force permutation search supports at most " + MAX_BRUTE_FORCE_N + " jobs");
        }
        List<DeadlineJob> current = new ArrayList<>(jobs);
        DeadlineScheduleResult[] best = new DeadlineScheduleResult[1];
        permute(current, 0, best);
        return best[0];
    }

    private static void permute(List<DeadlineJob> arr, int idx, DeadlineScheduleResult[] best) {
        if (idx == arr.size()) {
            DeadlineScheduleResult candidate = DeadlineScheduler.evaluate(arr);
            if (best[0] == null || candidate.maxLatenessMs() < best[0].maxLatenessMs()) {
                best[0] = candidate;
            }
            return;
        }
        for (int i = idx; i < arr.size(); i++) {
            Collections.swap(arr, idx, i);
            permute(arr, idx + 1, best);
            Collections.swap(arr, idx, i);
        }
    }
}
