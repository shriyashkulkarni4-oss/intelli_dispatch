package com.intellidispatch.analysis;

import java.util.List;

/**
 * Interface for Stage 7 deadline-aware single-machine scheduling (Unit IV, Greedy).
 */
public interface DeadlineScheduler {

    record DeadlineJob(long id, long processingTimeMs, long deadlineMs, double priorityScore) {
    }

    record DeadlineScheduleResult(
            List<DeadlineJob> orderedJobs,
            long maxLatenessMs,
            long totalTardinessMs,
            int missedDeadlineCount
    ) {
    }

    String name();

    DeadlineScheduleResult schedule(List<DeadlineJob> jobs);

    static DeadlineScheduleResult evaluate(List<DeadlineJob> order) {
        long time = 0L;
        long maxLateness = Long.MIN_VALUE;
        long totalTardiness = 0L;
        int missed = 0;

        for (DeadlineJob job : order) {
            time += Math.max(0L, job.processingTimeMs());
            long lateness = time - job.deadlineMs();
            if (lateness > maxLateness) {
                maxLateness = lateness;
            }
            if (lateness > 0L) {
                totalTardiness += lateness;
                missed++;
            }
        }
        if (order.isEmpty()) {
            maxLateness = 0L;
        }
        return new DeadlineScheduleResult(List.copyOf(order), maxLateness, totalTardiness, missed);
    }
}
