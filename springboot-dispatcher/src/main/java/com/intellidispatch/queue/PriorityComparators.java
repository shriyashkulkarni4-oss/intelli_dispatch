package com.intellidispatch.queue;

import java.util.Comparator;

/**
 * Total-order comparators for priority scheduling.
 * Higher {@code priorityScore} comes first; ties are broken by earlier {@code createdAt},
 * then by smaller {@code tieBreakerId}.
 */
public final class PriorityComparators {

    private PriorityComparators() {
    }

    /**
     * Orders the highest-priority item first (negative comparison when {@code a} should be
     * dequeued before {@code b}).
     */
    public static final Comparator<Prioritizable> HIGHEST_PRIORITY_FIRST = (a, b) -> {
        int scoreCmp = Double.compare(b.priorityScore(), a.priorityScore());
        if (scoreCmp != 0) {
            return scoreCmp;
        }
        int timeCmp = a.createdAt().compareTo(b.createdAt());
        if (timeCmp != 0) {
            return timeCmp;
        }
        return Long.compare(a.tieBreakerId(), b.tieBreakerId());
    };
}
