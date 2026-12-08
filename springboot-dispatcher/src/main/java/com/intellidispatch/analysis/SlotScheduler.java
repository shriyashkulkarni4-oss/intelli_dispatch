package com.intellidispatch.analysis;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Interface and conflict-graph model for Stage 8 conflict-free slot assignment (Unit IV, Backtracking).
 */
public interface SlotScheduler {

    record SlotTask(long id, String recipientUser, String channel, double priorityScore) {
    }

    record SlotAssignmentResult(
            String algorithm,
            int slotsUsed,
            Map<Long, Integer> slotByTaskId,
            boolean timedOut,
            long elapsedNanos,
            int conflictEdgeCount
    ) {
        public boolean isValid(List<SlotTask> tasks, Map<String, Integer> channelRateLimits) {
            if (slotByTaskId.size() != tasks.size()) {
                return false;
            }
            Map<Integer, Set<String>> usersInSlot = new HashMap<>();
            Map<Integer, Map<String, Integer>> channelCountInSlot = new HashMap<>();

            for (SlotTask t : tasks) {
                Integer slot = slotByTaskId.get(t.id());
                if (slot == null || slot < 0) {
                    return false;
                }
                if (!usersInSlot.computeIfAbsent(slot, k -> new HashSet<>()).add(t.recipientUser())) {
                    return false;
                }
                int limit = Math.max(1, channelRateLimits.getOrDefault(t.channel(), 1));
                Map<String, Integer> counts = channelCountInSlot.computeIfAbsent(slot, k -> new HashMap<>());
                int next = counts.getOrDefault(t.channel(), 0) + 1;
                if (next > limit) {
                    return false;
                }
                counts.put(t.channel(), next);
            }
            return true;
        }
    }

    String name();

    SlotAssignmentResult assignSlots(
            List<SlotTask> tasks,
            Map<String, Integer> channelRateLimits,
            long timeoutMs
    );

    /**
     * Undirected conflict graph where an edge connects tasks sharing the same user
     * or sharing a channel whose per-slot rate limit is 1.
     */
    static boolean[][] buildConflictMatrix(List<SlotTask> tasks, Map<String, Integer> channelRateLimits) {
        int n = tasks.size();
        boolean[][] adj = new boolean[n][n];
        for (int i = 0; i < n; i++) {
            SlotTask a = tasks.get(i);
            for (int j = i + 1; j < n; j++) {
                SlotTask b = tasks.get(j);
                boolean sameUser = a.recipientUser().equals(b.recipientUser());
                boolean sameUnitLimitChannel = a.channel().equals(b.channel())
                        && channelRateLimits.getOrDefault(a.channel(), 1) <= 1;
                if (sameUser || sameUnitLimitChannel) {
                    adj[i][j] = true;
                    adj[j][i] = true;
                }
            }
        }
        return adj;
    }

    static int countEdges(boolean[][] adj) {
        int edges = 0;
        for (int i = 0; i < adj.length; i++) {
            for (int j = i + 1; j < adj.length; j++) {
                if (adj[i][j]) {
                    edges++;
                }
            }
        }
        return edges;
    }
}
