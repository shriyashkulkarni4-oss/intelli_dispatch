package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stage 10 Baseline: Greedy first-available worker assignment without augmenting-path re-routing.
 * Complexity: {@code O(n * deg)} time, {@code O(w)} space. May miss valid matches that require augmenting paths.
 */
public class GreedyWorkerAssigner implements WorkerAssigner {

    @Override
    public String name() {
        return "GREEDY_WORKER_ASSIGNER";
    }

    @Override
    public FlowAssignmentResult assign(List<FlowNotification> notifications, List<WorkerCapacity> workers) {
        Objects.requireNonNull(notifications, "notifications must not be null");
        Objects.requireNonNull(workers, "workers must not be null");
        long start = System.nanoTime();

        Map<String, Integer> remaining = new LinkedHashMap<>();
        for (WorkerCapacity wc : workers) {
            remaining.put(wc.workerId(), Math.max(0, wc.capacity()));
        }

        List<WorkerAssignment> assignments = new ArrayList<>();
        for (FlowNotification notif : notifications) {
            if (notif.eligibleWorkers() == null) {
                continue;
            }
            for (String workerId : notif.eligibleWorkers()) {
                int cap = remaining.getOrDefault(workerId, 0);
                if (cap > 0) {
                    remaining.put(workerId, cap - 1);
                    assignments.add(new WorkerAssignment(notif.id(), workerId));
                    break;
                }
            }
        }

        List<String> saturated = new ArrayList<>();
        for (Map.Entry<String, Integer> e : remaining.entrySet()) {
            if (e.getValue() == 0) {
                saturated.add(e.getKey());
            }
        }

        return new FlowAssignmentResult(
                name(),
                assignments.size(),
                notifications.size(),
                assignments,
                List.of(),
                saturated,
                assignments.size(),
                System.nanoTime() - start
        );
    }
}
