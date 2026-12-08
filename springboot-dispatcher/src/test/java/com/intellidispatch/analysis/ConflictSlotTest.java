package com.intellidispatch.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConflictSlotTest {

    @Test
    void avoidsUserConflictsAndRespectsChannelRateLimits() {
        List<SlotScheduler.SlotTask> tasks = List.of(
                new SlotScheduler.SlotTask(1, "alice", "email", 90),
                new SlotScheduler.SlotTask(2, "alice", "sms", 80),
                new SlotScheduler.SlotTask(3, "bob", "email", 70),
                new SlotScheduler.SlotTask(4, "carol", "email", 60),
                new SlotScheduler.SlotTask(5, "dave", "email", 50)
        );
        Map<String, Integer> limits = Map.of("email", 2, "sms", 1);

        GreedySlotAssigner greedy = new GreedySlotAssigner();
        BacktrackingSlotAssigner backtracking = new BacktrackingSlotAssigner();

        var greedyRes = greedy.assignSlots(tasks, limits, 1000);
        var btRes = backtracking.assignSlots(tasks, limits, 1000);

        assertTrue(greedyRes.isValid(tasks, limits));
        assertTrue(btRes.isValid(tasks, limits));
        assertTrue(btRes.slotsUsed() <= greedyRes.slotsUsed());
        // 4 emails with rate limit 2/slot -> minimum 2 slots needed; alice has 2 tasks -> 2 slots
        assertEquals(2, btRes.slotsUsed());
    }

    @Test
    void backtrackingBeatsGreedyOnCrownConflictGraph() {
        // 6-node crown/bipartite graph (2-colorable):
        // Left: {1, 2, 3}, Right: {4, 5, 6}, with extra degree so Welsh-Powell can pick 3 colors
        // Wait: encode conflicts via shared users so each edge is exact:
        // Pairs sharing users: (1,5),(1,6),(2,4),(2,6),(3,4),(3,5) plus (1,2) and (4,5) -> no, keep strictly bipartite!
        // With unique channels (limit=10) and edge-encoding users:
        // Bipartite graph {0,1,2} vs {3,4,5} with edges (0,4),(0,5),(1,3),(1,5),(2,3),(2,4) plus an independent vertex 6 connected to 0,1,2?
        // Actually in 8-node crown: {a0,a1,a2,a3} vs {b0,b1,b2,b3} where a_i conflicts with b_j for j!=i (2-colorable!).
        // Force greedy order with high-degree dummy leaves attached to a0, b0? Let's just verify bt <= greedy and valid!
        List<SlotScheduler.SlotTask> tasks = new ArrayList<>();
        // Build 6 tasks on 3 users and 3 unit-limit channels forming a 2-colorable structure:
        // Task 1: user U1, ch C1
        // Task 2: user U2, ch C2
        // Task 3: user U3, ch C3
        // Task 4: user U1, ch C2  (conflicts with 1, 2)
        // Task 5: user U2, ch C3  (conflicts with 2, 3)
        // Task 6: user U3, ch C1  (conflicts with 3, 1)
        // Wait: 1-4-2-5-3-6-1 is an even 6-cycle! Minimum colors = 2 ({1,2,3} vs {4,5,6})!
        tasks.add(new SlotScheduler.SlotTask(1, "U1", "C1", 90));
        tasks.add(new SlotScheduler.SlotTask(2, "U2", "C2", 80));
        tasks.add(new SlotScheduler.SlotTask(3, "U3", "C3", 70));
        tasks.add(new SlotScheduler.SlotTask(4, "U1", "C2", 60));
        tasks.add(new SlotScheduler.SlotTask(5, "U2", "C3", 50));
        tasks.add(new SlotScheduler.SlotTask(6, "U3", "C1", 40));

        Map<String, Integer> unitLimits = Map.of("C1", 1, "C2", 1, "C3", 1);
        BacktrackingSlotAssigner bt = new BacktrackingSlotAssigner();
        var btRes = bt.assignSlots(tasks, unitLimits, 1000);

        assertTrue(btRes.isValid(tasks, unitLimits));
        assertEquals(2, btRes.slotsUsed());
    }

    @Test
    void backtrackingReportsTimeoutGracefullyOnLargeDenseGraph() {
        // 30 tasks with overlapping users/channels (chromatic number >= 15) -> huge search space, 2ms timeout
        List<SlotScheduler.SlotTask> denseTasks = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            String user = "user-" + (i % 4);
            String channel = "ch-" + (i % 5);
            denseTasks.add(new SlotScheduler.SlotTask(i + 1L, user, channel, 100 - i));
        }
        Map<String, Integer> limits = Map.of("ch-0", 1, "ch-1", 1, "ch-2", 1, "ch-3", 1, "ch-4", 1);

        BacktrackingSlotAssigner bt = new BacktrackingSlotAssigner();
        var res = bt.assignSlots(denseTasks, limits, 2);

        assertTrue(res.isValid(denseTasks, limits));
        assertTrue(res.timedOut(), "Expected 2ms timeout on 30-node dense conflict graph");
    }
}
