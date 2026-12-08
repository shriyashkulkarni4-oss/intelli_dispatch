package com.intellidispatch.analysis;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stage 8: Conflict-Free Slot Assignment via Backtracking with Pruning (Unit IV, Backtracking).
 *
 * <p>Paradigm: Backtracking + Branch-and-Bound Pruning + Symmetry Breaking.
 *
 * <p>Problem: Given {@code n} notifications, build the conflict graph (same recipient user,
 * or same channel subject to per-slot rate limits) and assign each notification to the minimum
 * number of conflict-free time slots.
 *
 * <p>Pruning &amp; Bounds:
 * <ol>
 *   <li>Initializes upper bound {@code bestSlots} from {@link GreedySlotAssigner}.</li>
 *   <li>Orders vertices by conflict degree descending (most-constrained first).</li>
 *   <li>Prunes immediately whenever {@code maxSlotUsed + 1 >= bestSlots}.</li>
 *   <li>Symmetry breaking: a vertex only tries existing slots {@code 0..maxSlotUsed} plus
 *       at most one fresh slot {@code maxSlotUsed + 1}.</li>
 *   <li>Enforces a wall-clock {@code timeoutMs} and reports {@code timedOut=true} if exact search
 *       exceeds budget, returning the best valid assignment found so far.</li>
 * </ol>
 *
 * <p>Complexity: Exponential worst case {@code O(k^n)} where {@code k} is slot count,
 * {@code O(V^2)} space for the conflict matrix and {@code O(V)} recursion depth.
 */
public class BacktrackingSlotAssigner implements SlotScheduler {

    private final GreedySlotAssigner greedyBaseline = new GreedySlotAssigner();

    @Override
    public String name() {
        return "BACKTRACKING_SLOT_ASSIGNER";
    }

    @Override
    public SlotAssignmentResult assignSlots(
            List<SlotTask> tasks,
            Map<String, Integer> channelRateLimits,
            long timeoutMs) {
        Objects.requireNonNull(tasks, "tasks must not be null");
        Map<String, Integer> limits = channelRateLimits == null ? Map.of() : channelRateLimits;
        long startNanos = System.nanoTime();
        int n = tasks.size();
        if (n == 0) {
            return new SlotAssignmentResult(name(), 0, Map.of(), false, System.nanoTime() - startNanos, 0);
        }

        boolean[][] conflict = SlotScheduler.buildConflictMatrix(tasks, limits);
        int edgeCount = SlotScheduler.countEdges(conflict);

        // Initial upper bound from greedy coloring
        SlotAssignmentResult greedyInit = greedyBaseline.assignSlots(tasks, limits, timeoutMs);
        int[] bestSlotOf = new int[n];
        for (int i = 0; i < n; i++) {
            bestSlotOf[i] = greedyInit.slotByTaskId().get(tasks.get(i).id());
        }

        int[] degree = new int[n];
        List<Integer> orderList = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int d = 0;
            for (int j = 0; j < n; j++) {
                if (conflict[i][j]) {
                    d++;
                }
            }
            degree[i] = d;
            orderList.add(i);
        }
        orderList.sort(Comparator.comparingInt((Integer idx) -> degree[idx]).reversed()
                .thenComparingInt(idx -> idx));
        int[] order = orderList.stream().mapToInt(Integer::intValue).toArray();

        // Map channel names to compact integer IDs for fast array indexing inside recursion
        Map<String, Integer> channelIndex = new HashMap<>();
        int[] taskChannelId = new int[n];
        for (int i = 0; i < n; i++) {
            taskChannelId[i] = channelIndex.computeIfAbsent(tasks.get(i).channel(), k -> channelIndex.size());
        }
        int[] channelLimits = new int[channelIndex.size()];
        for (Map.Entry<String, Integer> e : channelIndex.entrySet()) {
            channelLimits[e.getValue()] = Math.max(1, limits.getOrDefault(e.getKey(), 1));
        }

        int[] currentSlot = new int[n];
        Arrays.fill(currentSlot, -1);
        int[][] slotChannelUsage = new int[n][channelIndex.size()];

        long deadlineNanos = timeoutMs > 0 ? startNanos + timeoutMs * 1_000_000L : Long.MAX_VALUE;
        SearchState state = new SearchState(greedyInit.slotsUsed(), bestSlotOf, deadlineNanos);

        backtrack(0, -1, n, order, conflict, taskChannelId, channelLimits, currentSlot, slotChannelUsage, state);

        Map<Long, Integer> mapping = new LinkedHashMap<>(n);
        for (int i = 0; i < n; i++) {
            mapping.put(tasks.get(i).id(), state.bestSlotOf[i]);
        }
        long elapsed = System.nanoTime() - startNanos;
        return new SlotAssignmentResult(name(), state.bestSlots, mapping, state.timedOut, elapsed, edgeCount);
    }

    private void backtrack(
            int depth,
            int maxSlotUsed,
            int n,
            int[] order,
            boolean[][] conflict,
            int[] taskChannelId,
            int[] channelLimits,
            int[] currentSlot,
            int[][] slotChannelUsage,
            SearchState state) {
        if (state.timedOut) {
            return;
        }
        if ((++state.nodesVisited & 63L) == 0L && System.nanoTime() >= state.deadlineNanos) {
            state.timedOut = true;
            return;
        }
        if (maxSlotUsed + 1 >= state.bestSlots) {
            return; // Branch-and-bound prune
        }
        if (depth == n) {
            state.bestSlots = maxSlotUsed + 1;
            System.arraycopy(currentSlot, 0, state.bestSlotOf, 0, n);
            return;
        }

        int u = order[depth];
        int ch = taskChannelId[u];
        int limit = channelLimits[ch];

        // Symmetry breaking: only try existing slots 0..maxSlotUsed and at most one new slot maxSlotUsed+1
        int maxCandidateSlot = Math.min(maxSlotUsed + 1, state.bestSlots - 2);
        for (int slot = 0; slot <= maxCandidateSlot; slot++) {
            if (slotChannelUsage[slot][ch] >= limit) {
                continue;
            }
            if (hasConflictInSlot(u, slot, conflict, currentSlot)) {
                continue;
            }
            currentSlot[u] = slot;
            slotChannelUsage[slot][ch]++;
            backtrack(depth + 1, Math.max(maxSlotUsed, slot), n, order, conflict,
                    taskChannelId, channelLimits, currentSlot, slotChannelUsage, state);
            slotChannelUsage[slot][ch]--;
            currentSlot[u] = -1;
            if (state.timedOut) {
                return;
            }
        }
    }

    private static boolean hasConflictInSlot(int u, int slot, boolean[][] conflict, int[] currentSlot) {
        for (int v = 0; v < conflict.length; v++) {
            if (conflict[u][v] && currentSlot[v] == slot) {
                return true;
            }
        }
        return false;
    }

    private static final class SearchState {
        int bestSlots;
        final int[] bestSlotOf;
        final long deadlineNanos;
        long nodesVisited = 0L;
        boolean timedOut = false;

        SearchState(int bestSlots, int[] bestSlotOf, long deadlineNanos) {
            this.bestSlots = bestSlots;
            this.bestSlotOf = bestSlotOf;
            this.deadlineNanos = deadlineNanos;
        }
    }
}
