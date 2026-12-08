package com.intellidispatch.analysis;

import java.util.List;

/**
 * Interface and network-flow model for Stage 10 capacity-constrained worker/channel assignment
 * (Unit V, Network Flow).
 */
public interface WorkerAssigner {

    record FlowNotification(long id, List<String> eligibleWorkers) {
    }

    record WorkerCapacity(String workerId, int capacity) {
    }

    record WorkerAssignment(long notificationId, String workerId) {
    }

    record CutEdge(String fromNode, String toNode, int capacity) {
    }

    record FlowAssignmentResult(
            String algorithm,
            int maxFlow,
            int totalRequested,
            List<WorkerAssignment> assignments,
            List<CutEdge> minCutEdges,
            List<String> bottleneckWorkers,
            int minCutCapacitySum,
            long elapsedNanos
    ) {
    }

    String name();

    FlowAssignmentResult assign(List<FlowNotification> notifications, List<WorkerCapacity> workers);
}
