package com.intellidispatch.analysis;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;

/**
 * Stage 10: Ford-Fulkerson Maximum Flow with BFS Augmenting Paths (Edmonds-Karp, Unit V).
 *
 * <p>Paradigm: Network Flow / Max-Flow Min-Cut Theorem.
 *
 * <p>Network Construction:
 * <ul>
 *   <li>{@code SOURCE -> notification_i} with capacity 1</li>
 *   <li>{@code notification_i -> worker_j} with capacity 1 for each eligible worker/channel</li>
 *   <li>{@code worker_j -> SINK} with capacity {@code C_j}</li>
 * </ul>
 *
 * <p>Complexity:
 * <ul>
 *   <li>Time: {@code O(V * E^2)} worst case (Edmonds-Karp BFS shortest augmenting paths);
 *       for this unit-notification bipartite network, flow is bounded by {@code n} so at most
 *       {@code min(n, sum C_j)} augmentations run in {@code O(maxFlow * E)}.</li>
 *   <li>Space: {@code O(V + E)} for residual adjacency lists and BFS parent arrays.</li>
 * </ul>
 */
public class FordFulkersonAssigner implements WorkerAssigner {

    private static final class Edge {
        final int to;
        final int rev;
        int cap;
        final int originalCap;

        Edge(int to, int rev, int cap, int originalCap) {
            this.to = to;
            this.rev = rev;
            this.cap = cap;
            this.originalCap = originalCap;
        }
    }

    @Override
    public String name() {
        return "FORD_FULKERSON_BFS";
    }

    @Override
    public FlowAssignmentResult assign(List<FlowNotification> notifications, List<WorkerCapacity> workers) {
        Objects.requireNonNull(notifications, "notifications must not be null");
        Objects.requireNonNull(workers, "workers must not be null");
        long start = System.nanoTime();

        int n = notifications.size();
        int w = workers.size();
        int source = 0;
        int sink = 1 + n + w;
        int numNodes = sink + 1;

        List<List<Edge>> graph = new ArrayList<>(numNodes);
        String[] nodeLabels = new String[numNodes];
        for (int i = 0; i < numNodes; i++) {
            graph.add(new ArrayList<>());
        }
        nodeLabels[source] = "SOURCE";
        nodeLabels[sink] = "SINK";

        Map<String, Integer> workerNodeMap = new LinkedHashMap<>();
        for (int j = 0; j < w; j++) {
            WorkerCapacity wc = workers.get(j);
            int workerNode = 1 + n + j;
            nodeLabels[workerNode] = "worker:" + wc.workerId();
            workerNodeMap.put(wc.workerId(), workerNode);
            if (wc.capacity() > 0) {
                addEdge(graph, workerNode, sink, wc.capacity());
            }
        }

        for (int i = 0; i < n; i++) {
            FlowNotification notif = notifications.get(i);
            int notifNode = 1 + i;
            nodeLabels[notifNode] = "notif:" + notif.id();
            addEdge(graph, source, notifNode, 1);

            if (notif.eligibleWorkers() != null) {
                for (String workerId : notif.eligibleWorkers()) {
                    Integer workerNode = workerNodeMap.get(workerId);
                    if (workerNode != null) {
                        addEdge(graph, notifNode, workerNode, 1);
                    }
                }
            }
        }

        int maxFlow = 0;
        int[] parentNode = new int[numNodes];
        int[] parentEdgeIdx = new int[numNodes];

        // Edmonds-Karp: BFS shortest augmenting path on residual graph
        while (true) {
            Arrays.fill(parentNode, -1);
            parentNode[source] = source;
            Queue<Integer> queue = new ArrayDeque<>();
            queue.add(source);

            while (!queue.isEmpty() && parentNode[sink] == -1) {
                int u = queue.poll();
                List<Edge> edges = graph.get(u);
                for (int idx = 0; idx < edges.size(); idx++) {
                    Edge e = edges.get(idx);
                    if (parentNode[e.to] == -1 && e.cap > 0) {
                        parentNode[e.to] = u;
                        parentEdgeIdx[e.to] = idx;
                        queue.add(e.to);
                        if (e.to == sink) {
                            break;
                        }
                    }
                }
            }

            if (parentNode[sink] == -1) {
                break;
            }

            int pathFlow = Integer.MAX_VALUE;
            for (int v = sink; v != source; v = parentNode[v]) {
                Edge e = graph.get(parentNode[v]).get(parentEdgeIdx[v]);
                pathFlow = Math.min(pathFlow, e.cap);
            }
            for (int v = sink; v != source; v = parentNode[v]) {
                int u = parentNode[v];
                Edge e = graph.get(u).get(parentEdgeIdx[v]);
                e.cap -= pathFlow;
                graph.get(v).get(e.rev).cap += pathFlow;
            }
            maxFlow += pathFlow;
        }

        // Extract assignments: notification -> worker edge with originalCap == 1 and residual cap == 0
        List<WorkerAssignment> assignments = new ArrayList<>(maxFlow);
        for (int i = 0; i < n; i++) {
            int notifNode = 1 + i;
            for (Edge e : graph.get(notifNode)) {
                if (e.originalCap == 1 && e.cap == 0 && e.to > n && e.to < sink) {
                    String workerId = workers.get(e.to - 1 - n).workerId();
                    assignments.add(new WorkerAssignment(notifications.get(i).id(), workerId));
                    break;
                }
            }
        }

        // Compute S-T Min-Cut from residual reachability
        boolean[] reachable = new boolean[numNodes];
        Queue<Integer> cutQueue = new ArrayDeque<>();
        reachable[source] = true;
        cutQueue.add(source);
        while (!cutQueue.isEmpty()) {
            int u = cutQueue.poll();
            for (Edge e : graph.get(u)) {
                if (!reachable[e.to] && e.cap > 0) {
                    reachable[e.to] = true;
                    cutQueue.add(e.to);
                }
            }
        }

        List<CutEdge> minCutEdges = new ArrayList<>();
        List<String> bottleneckWorkers = new ArrayList<>();
        int cutCapSum = 0;
        for (int u = 0; u < numNodes; u++) {
            if (!reachable[u]) {
                continue;
            }
            for (Edge e : graph.get(u)) {
                if (e.originalCap > 0 && !reachable[e.to]) {
                    minCutEdges.add(new CutEdge(nodeLabels[u], nodeLabels[e.to], e.originalCap));
                    cutCapSum += e.originalCap;
                    if (u > n && u < sink && e.to == sink) {
                        bottleneckWorkers.add(workers.get(u - 1 - n).workerId());
                    }
                }
            }
        }

        return new FlowAssignmentResult(
                name(),
                maxFlow,
                n,
                assignments,
                minCutEdges,
                bottleneckWorkers,
                cutCapSum,
                System.nanoTime() - start
        );
    }

    private static void addEdge(List<List<Edge>> graph, int from, int to, int capacity) {
        Edge fwd = new Edge(to, graph.get(to).size(), capacity, capacity);
        Edge rev = new Edge(from, graph.get(from).size(), 0, 0);
        graph.get(from).add(fwd);
        graph.get(to).add(rev);
    }
}
