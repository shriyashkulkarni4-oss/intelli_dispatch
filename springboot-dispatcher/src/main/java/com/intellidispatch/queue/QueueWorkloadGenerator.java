package com.intellidispatch.queue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Synthetic workload generator for Unit I best-, average-, and worst-case queue analysis.
 */
public final class QueueWorkloadGenerator {

    public enum WorkloadType {
        ASCENDING,
        DESCENDING,
        RANDOM,
        CLUSTERED
    }

    private QueueWorkloadGenerator() {
    }

    public static List<QueueItem> generate(WorkloadType type, int n, long seed) {
        List<QueueItem> items = new ArrayList<>(n);
        Random rng = new Random(seed);
        Instant base = Instant.ofEpochSecond(1_700_000_000L);

        for (int i = 0; i < n; i++) {
            double score = switch (type) {
                case ASCENDING -> (n <= 1) ? 50.0 : (100.0 * i) / (n - 1);
                case DESCENDING -> (n <= 1) ? 50.0 : 100.0 - ((100.0 * i) / (n - 1));
                case RANDOM -> Math.round(rng.nextDouble() * 10000.0) / 100.0;
                case CLUSTERED -> {
                    int tier = rng.nextInt(4);
                    yield switch (tier) {
                        case 0 -> 95.0;
                        case 1 -> 75.0;
                        case 2 -> 50.0;
                        default -> 20.0;
                    };
                }
            };
            // Vary timestamps slightly so tie-breaking on createdAt is exercised on clustered workloads
            Instant createdAt = base.plusMillis((i % 7) * 100L + (i / 7));
            items.add(new QueueItem(i + 1L, score, createdAt));
        }
        return items;
    }
}
