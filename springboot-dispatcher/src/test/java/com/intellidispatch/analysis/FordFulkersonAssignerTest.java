package com.intellidispatch.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FordFulkersonAssignerTest {

    @Test
    void augmentingPathBeatsGreedyAndSatisfiesMaxFlowMinCutTheorem() {
        // Notification 1 eligible for [W1, W2]; Notification 2 eligible ONLY for [W1].
        // Greedy assigns N1 -> W1 and gets stuck (flow 1).
        // Ford-Fulkerson re-routes N1 -> W2 and assigns N2 -> W1 (maxFlow = 2).
        List<WorkerAssigner.FlowNotification> notifications = List.of(
                new WorkerAssigner.FlowNotification(1L, List.of("W1", "W2")),
                new WorkerAssigner.FlowNotification(2L, List.of("W1"))
        );
        List<WorkerAssigner.WorkerCapacity> workers = List.of(
                new WorkerAssigner.WorkerCapacity("W1", 1),
                new WorkerAssigner.WorkerCapacity("W2", 1)
        );

        GreedyWorkerAssigner greedy = new GreedyWorkerAssigner();
        FordFulkersonAssigner ff = new FordFulkersonAssigner();

        var greedyRes = greedy.assign(notifications, workers);
        var ffRes = ff.assign(notifications, workers);

        assertEquals(1, greedyRes.maxFlow());
        assertEquals(2, ffRes.maxFlow());
        assertEquals(2, ffRes.assignments().size());
        assertEquals(ffRes.maxFlow(), ffRes.minCutCapacitySum());
    }

    @Test
    void identifiesBottleneckWorkersWhenCapacityLimitsThroughput() {
        // 5 notifications all eligible for W1 (cap 2) or W2 (cap 1) -> maxFlow = 3, minCut = W1(2) + W2(1) = 3
        List<WorkerAssigner.FlowNotification> notifications = List.of(
                new WorkerAssigner.FlowNotification(1L, List.of("W1", "W2")),
                new WorkerAssigner.FlowNotification(2L, List.of("W1", "W2")),
                new WorkerAssigner.FlowNotification(3L, List.of("W1")),
                new WorkerAssigner.FlowNotification(4L, List.of("W1", "W2")),
                new WorkerAssigner.FlowNotification(5L, List.of("W2"))
        );
        List<WorkerAssigner.WorkerCapacity> workers = List.of(
                new WorkerAssigner.WorkerCapacity("W1", 2),
                new WorkerAssigner.WorkerCapacity("W2", 1)
        );

        FordFulkersonAssigner ff = new FordFulkersonAssigner();
        var res = ff.assign(notifications, workers);

        assertEquals(3, res.maxFlow());
        assertEquals(3, res.minCutCapacitySum());
        assertTrue(res.bottleneckWorkers().containsAll(List.of("W1", "W2")));
    }
}
