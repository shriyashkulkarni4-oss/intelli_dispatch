package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stage 8 Baseline: Greedy graph coloring (Welsh-Powell degree-descending heuristic).
 *
 * <p>Complexity: {@code O(V^2)} to build the conflict matrix and assign lowest feasible slots,
 * {@code O(V^2)} space. Fast polynomial baseline, but may use more slots than optimal.
 */
public class GreedySlotAssigner implements SlotScheduler {

    @Override
    public String name() {
        return "GREEDY_COLORING";
    }

    @Override
    public SlotAssignmentResult assignSlots(
            List<SlotTask> tasks,
            Map<String, Integer> channelRateLimits,
            long timeoutMs) {
        Objects.requireNonNull(tasks, "tasks must not be null");
        Map<String, Integer> limits = channelRateLimits == null ? Map.of() : channelRateLimits;
        long start = System.nanoTime();
        int n = tasks.size();
        if (n == 0) {
            return new SlotAssignmentResult(name(), 0, Map.of(), false, System.nanoTime() - start, 0);
        }

        boolean[][] conflict = SlotScheduler.buildConflictMatrix(tasks, limits);
        int edgeCount = SlotScheduler.countEdges(conflict);
        int[] degree = new int[n];
        List<Integer> order = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int d = 0;
            for (int j = 0; j < n; j++) {
                if (conflict[i][j]) {
                    d++;
                }
            }
            degree[i] = d;
            order.add(i);
        }
        order.sort(Comparator.comparingInt((Integer idx) -> degree[idx]).reversed()
                .thenComparing(Comparator.comparingDouble((Integer idx) -> tasks.get(idx).priorityScore()).reversed()));

        int[] slotOf = new int[n];
        for (int i = 0; i < n; i++) {
            slotOf[i] = -1;
        }
        List<Map<String, Integer>> slotChannelCounts = new ArrayList<>();
        int maxSlot = -1;

        for (int u : order) {
            SlotTask task = tasks.get(u);
            int limit = Math.max(1, limits.getOrDefault(task.channel(), 1));
            int assigned = 0;
            while (true) {
                if (assigned == slotChannelCounts.size()) {
                    slotChannelCounts.add(new HashMap<>());
                }
                if (isFeasibleSlot(u, assigned, task.channel(), limit, conflict, slotOf, slotChannelCounts)) {
                    slotOf[u] = assigned;
                    slotChannelCounts.get(assigned).merge(task.channel(), 1, Integer::sum);
                    if (assigned > maxSlot) {
                        maxSlot = assigned;
                    }
                    break;
                }
                assigned++;
            }
        }

        Map<Long, Integer> mapping = new LinkedHashMap<>(n);
        for (int i = 0; i < n; i++) {
            mapping.put(tasks.get(i).id(), slotOf[i]);
        }
        long elapsed = System.nanoTime() - start;
        return new SlotAssignmentResult(name(), maxSlot + 1, mapping, false, elapsed, edgeCount);
    }

    private static boolean isFeasibleSlot(
            int u,
            int slot,
            String channel,
            int limit,
            boolean[][] conflict,
            int[] slotOf,
            List<Map<String, Integer>> slotChannelCounts) {
        int currentChannelCount = slotChannelCounts.get(slot).getOrDefault(channel, 0);
        if (currentChannelCount >= limit) {
            return false;
        }
        for (int v = 0; v < conflict.length; v++) {
            if (conflict[u][v] && slotOf[v] == slot) {
                return false;
            }
        }
        return true;
    }
}
