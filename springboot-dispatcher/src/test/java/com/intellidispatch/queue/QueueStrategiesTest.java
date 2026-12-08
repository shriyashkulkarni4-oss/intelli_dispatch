package com.intellidispatch.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class QueueStrategiesTest {

    @Test
    void fifoPreservesArrivalOrderIgnoringPriority() {
        NotificationQueue<QueueItem> fifo = new FifoQueue<>();
        Instant t0 = Instant.parse("2026-12-01T10:00:00Z");

        fifo.enqueue(new QueueItem(1, 20.0, t0));
        fifo.enqueue(new QueueItem(2, 99.0, t0.plusSeconds(1)));
        fifo.enqueue(new QueueItem(3, 50.0, t0.plusSeconds(2)));

        assertEquals(3, fifo.maxObservedSize());
        assertEquals(1L, fifo.peek().id());
        assertEquals(List.of(1L, 2L, 3L), fifo.dequeueBatch(5).stream().map(QueueItem::id).toList());
        assertTrue(fifo.isEmpty());
        assertNull(fifo.dequeue());
    }

    @Test
    void priorityStrategiesBreakTiesByEarlierCreatedAt() {
        Instant t0 = Instant.parse("2026-12-01T10:00:00Z");
        List<QueueItem> input = List.of(
                new QueueItem(10, 80.0, t0.plusSeconds(30)),
                new QueueItem(11, 80.0, t0.plusSeconds(5)),
                new QueueItem(12, 95.0, t0.plusSeconds(60)),
                new QueueItem(13, 80.0, t0.plusSeconds(10)),
                new QueueItem(14, 40.0, t0)
        );

        for (QueueStrategyType type : List.of(
                QueueStrategyType.SORTED_LIST,
                QueueStrategyType.HEAP_PRIORITY_QUEUE,
                QueueStrategyType.CUSTOM_BINARY_HEAP)) {
            NotificationQueue<QueueItem> queue = type.createQueue();
            for (QueueItem item : input) {
                queue.enqueue(item);
            }
            List<Long> order = new ArrayList<>();
            while (!queue.isEmpty()) {
                order.add(queue.dequeue().id());
            }
            assertEquals(List.of(12L, 11L, 13L, 10L, 14L), order, "Order mismatch for " + type);
            assertNull(queue.peek());
        }
    }

    @Test
    void customBinaryHeapBuildFromMaintainsHeapInvariantAcrossAllWorkloads() {
        for (QueueWorkloadGenerator.WorkloadType workload : QueueWorkloadGenerator.WorkloadType.values()) {
            List<QueueItem> items = QueueWorkloadGenerator.generate(workload, 500, 42L);
            CustomBinaryHeap<QueueItem> customHeap = new CustomBinaryHeap<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);
            customHeap.buildFrom(items);

            assertTrue(customHeap.isValidHeapInvariant(), "Heap invariant failed for " + workload);
            assertEquals(500, customHeap.size());
            assertEquals(500, customHeap.maxObservedSize());

            QueueItem prev = customHeap.dequeue();
            while (!customHeap.isEmpty()) {
                QueueItem curr = customHeap.dequeue();
                assertTrue(PriorityComparators.HIGHEST_PRIORITY_FIRST.compare(prev, curr) <= 0,
                        "Monotonic dequeue violated for " + workload);
                prev = curr;
            }
        }
    }

    @Test
    void clearResetsQueueAndMaxObservedSize() {
        CustomBinaryHeap<QueueItem> heap = new CustomBinaryHeap<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);
        heap.enqueue(new QueueItem(1, 50.0, Instant.now()));
        heap.enqueue(new QueueItem(2, 70.0, Instant.now()));
        assertEquals(2, heap.maxObservedSize());

        heap.clear();
        assertEquals(0, heap.size());
        assertEquals(0, heap.maxObservedSize());
        assertNull(heap.peek());
    }
}
