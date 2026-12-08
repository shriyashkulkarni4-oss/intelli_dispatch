package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Stage 7: Earliest Deadline First (EDF) Scheduler (Unit IV, Greedy).
 *
 * <p>Paradigm: Greedy Algorithm.
 *
 * <p>Problem: Given {@code n} notifications with processing times {@code p_i >= 0} and deadlines
 * {@code d_i}, order them on a single processor without idle time to minimize maximum lateness
 * {@code L_max = max_i (C_i - d_i)} where {@code C_i} is completion time.
 *
 * <p>Exchange-Argument Proof Summary (full proof in {@code docs/EDF_PROOF.md}):
 * Any schedule with an inversion {@code (i, j)} where {@code i} immediately precedes {@code j}
 * and {@code d_i > d_j} can swap {@code i} and {@code j} without hurting any other job, and
 * {@code max(L'_i, L'_j) <= max(L_i, L_j)}. Eliminating all inversions yields EDF without
 * increasing {@code L_max}.
 *
 * <p>Complexity: {@code O(n log n)} time for sorting + {@code O(n)} evaluation; {@code O(n)} space.
 */
public class EarliestDeadlineFirst implements DeadlineScheduler {

    private static final Comparator<DeadlineJob> EDF_COMPARATOR = (a, b) -> {
        int dlCmp = Long.compare(a.deadlineMs(), b.deadlineMs());
        if (dlCmp != 0) {
            return dlCmp;
        }
        int prioCmp = Double.compare(b.priorityScore(), a.priorityScore());
        if (prioCmp != 0) {
            return prioCmp;
        }
        return Long.compare(a.id(), b.id());
    };

    @Override
    public String name() {
        return "EARLIEST_DEADLINE_FIRST";
    }

    @Override
    public DeadlineScheduleResult schedule(List<DeadlineJob> jobs) {
        Objects.requireNonNull(jobs, "jobs must not be null");
        List<DeadlineJob> sorted = new ArrayList<>(jobs);
        sorted.sort(EDF_COMPARATOR);
        return DeadlineScheduler.evaluate(sorted);
    }
}
