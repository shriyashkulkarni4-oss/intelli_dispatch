package com.intellidispatch.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class HeapEquivalenceAndConcurrencyTest {

    @Test
    void randomizedEquivalenceAcrossSortedListAndBothHeaps() {
        long[] seeds = {17L, 99L, 2026L};
        for (long seed : seeds) {
            Random rng = new Random(seed);
            NotificationQueue<QueueItem> sortedList = new SortedListQueue<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);
            NotificationQueue<QueueItem> builtInHeap = new HeapPriorityQueue<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);
            CustomBinaryHeap<QueueItem> customHeap = new CustomBinaryHeap<>(PriorityComparators.HIGHEST_PRIORITY_FIRST);

            Instant base = Instant.ofEpochSecond(1_700_000_000L);
            long nextId = 1;

            for (int step = 0; step < 1200; step++) {
                int op = rng.nextInt(100);
                if (op < 55) {
                    // Clustered + continuous scores to exercise createdAt tie-breaking
                    double score = (step % 3 == 0) ? (rng.nextInt(5) * 20.0) : Math.round(rng.nextDouble() * 1000.0) / 10.0;
                    Instant createdAt = base.plusMillis(rng.nextInt(200));
                    QueueItem item = new QueueItem(nextId++, score, createdAt);

                    sortedList.enqueue(item);
                    builtInHeap.enqueue(item);
                    customHeap.enqueue(item);
                } else if (op < 80) {
                    assertEquals(sortedList.peek(), builtInHeap.peek());
                    assertEquals(builtInHeap.peek(), customHeap.peek());

                    QueueItem a = sortedList.dequeue();
                    QueueItem b = builtInHeap.dequeue();
                    QueueItem c = customHeap.dequeue();
                    assertEquals(a, b);
                    assertEquals(b, c);
                } else if (op < 92) {
                    int batchSize = 1 + rng.nextInt(5);
                    List<QueueItem> expectedBatch = sortedList.dequeueBatch(batchSize);
                    assertEquals(expectedBatch, builtInHeap.dequeueBatch(batchSize));
                    assertEquals(expectedBatch, customHeap.dequeueBatch(batchSize));
                } else {
                    // Bulk buildFrom equivalence
                    List<QueueItem> bulk = new ArrayList<>();
                    int k = 10 + rng.nextInt(30);
                    for (int i = 0; i < k; i++) {
                        bulk.add(new QueueItem(nextId++, rng.nextInt(10) * 10.0, base.plusMillis(rng.nextInt(50))));
                    }
                    sortedList.buildFrom(bulk);
                    builtInHeap.buildFrom(bulk);
                    customHeap.buildFrom(bulk);
                    assertTrue(customHeap.isValidHeapInvariant());
                }

                assertEquals(sortedList.size(), builtInHeap.size());
                assertEquals(builtInHeap.size(), customHeap.size());
                assertEquals(builtInHeap.peek(), customHeap.peek());
            }

            // Drain remaining items and verify exact equivalence
            while (!builtInHeap.isEmpty()) {
                QueueItem expected = sortedList.dequeue();
                assertEquals(expected, builtInHeap.dequeue());
                assertEquals(expected, customHeap.dequeue());
            }
            assertTrue(customHeap.isEmpty());
        }
    }

    @Test
    void concurrentProducersAndConsumersAreThreadSafeAcrossAllStrategies() throws Exception {
        for (QueueStrategyType strategy : QueueStrategyType.values()) {
            NotificationQueue<QueueItem> queue = strategy.createQueue();
            int producers = 4;
            int itemsPerProducer = 250;
            int totalExpected = producers * itemsPerProducer;

            Set<Long> dequeuedIds = ConcurrentHashMap.newKeySet();
            CountDownLatch producersDone = new CountDownLatch(producers);
            ExecutorService pool = Executors.newFixedThreadPool(8);

            Instant base = Instant.now();
            for (int p = 0; p < producers; p++) {
                final int producerIdx = p;
                pool.submit(() -> {
                    try {
                        for (int i = 0; i < itemsPerProducer; i++) {
                            long id = (long) producerIdx * itemsPerProducer + i + 1;
                            queue.enqueue(new QueueItem(id, (id * 17) % 100, base.plusMillis(id)));
                        }
                    } finally {
                        producersDone.countDown();
                    }
                });
            }

            List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());
            CountDownLatch consumersDone = new CountDownLatch(4);
            for (int c = 0; c < 4; c++) {
                pool.submit(() -> {
                    try {
                        while (producersDone.getCount() > 0 || !queue.isEmpty()) {
                            QueueItem item = queue.dequeue();
                            if (item != null) {
                                dequeuedIds.add(item.id());
                            } else {
                                Thread.yield();
                            }
                        }
                    } catch (Throwable t) {
                        errors.add(t);
                    } finally {
                        consumersDone.countDown();
                    }
                });
            }

            assertTrue(producersDone.await(15, TimeUnit.SECONDS));
            assertTrue(consumersDone.await(15, TimeUnit.SECONDS));
            pool.shutdownNow();

            assertTrue(errors.isEmpty(), "Unexpected concurrency errors for " + strategy + ": " + errors);
            assertEquals(totalExpected, dequeuedIds.size(), "Missing or duplicate items for " + strategy);
            assertEquals(new HashSet<>(dequeuedIds).size(), totalExpected);
            assertTrue(queue.isEmpty());
        }
    }
}
