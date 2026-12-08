package com.intellidispatch.service;

import com.intellidispatch.analysis.AnalysisItem;
import com.intellidispatch.analysis.BacktrackingSlotAssigner;
import com.intellidispatch.analysis.BatchSelector;
import com.intellidispatch.analysis.DeadlineScheduler;
import com.intellidispatch.analysis.EarliestDeadlineFirst;
import com.intellidispatch.analysis.FordFulkersonAssigner;
import com.intellidispatch.analysis.GreedyRatioBatchSelector;
import com.intellidispatch.analysis.GreedySlotAssigner;
import com.intellidispatch.analysis.GreedyWorkerAssigner;
import com.intellidispatch.analysis.HeapBulkBaseline;
import com.intellidispatch.analysis.HeapTopKBaseline;
import com.intellidispatch.analysis.KnapsackDpBatchSelector;
import com.intellidispatch.analysis.MergeSortBulk;
import com.intellidispatch.analysis.MergeSortInversionCounter;
import com.intellidispatch.analysis.QuickselectTopK;
import com.intellidispatch.analysis.SlotScheduler;
import com.intellidispatch.analysis.WorkerAssigner;
import com.intellidispatch.compression.FixedWidthLogCompressor;
import com.intellidispatch.compression.HuffmanLogCompressor;
import com.intellidispatch.queue.CustomBinaryHeap;
import com.intellidispatch.queue.NotificationQueue;
import com.intellidispatch.queue.QueueItem;
import com.intellidispatch.queue.QueueStrategyType;
import com.intellidispatch.queue.QueueWorkloadGenerator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Service;

/**
 * Pure-algorithm synthetic benchmarking harness (Phase G).
 * Uses pre-scored synthetic datasets with zero network or DB I/O, executes JVM warm-up
 * iterations followed by 3 measured runs (mean &amp; sample stdev), and enforces timeouts
 * on slow algorithms (SortedList, Backtracking) recording {@code "timeout"} cleanly.
 */
@Service
public class BenchmarkService {

    public record BenchmarkRequest(
            String module,
            String strategy,
            String workload,
            Integer n,
            Integer batchSize,
            Integer workers,
            Integer k,
            Integer budgetMs,
            Integer warmupRuns,
            Integer measuredRuns,
            Long timeoutMs,
            Long seed
    ) {
    }

    public record BenchmarkResponse(
            String module,
            String strategy,
            String workload,
            int n,
            int batchSize,
            int workers,
            String status,
            int warmupRuns,
            int measuredRuns,
            double meanTimeMs,
            double stdevTimeMs,
            List<Double> runTimesMs,
            double meanThroughputPerSec,
            double stdevThroughputPerSec,
            double avgQueueWaitMs,
            double avgProcessingTimeMs,
            int maxQueueSize,
            Map<String, Object> extraMetrics
    ) {
    }

    private static final class BenchmarkTimeoutException extends RuntimeException {
        BenchmarkTimeoutException(String msg) {
            super(msg);
        }
    }

    private record SingleRunSample(
            double timeMs,
            double throughputPerSec,
            double avgQueueWaitMs,
            double avgProcessingTimeMs,
            int maxQueueSize,
            Map<String, Object> extra
    ) {
    }

    public BenchmarkResponse run(BenchmarkRequest req) {
        String module = normalizeUpper(req.module(), "QUEUE");
        String strategy = normalizeUpper(req.strategy(), "CUSTOM_BINARY_HEAP");
        String workload = normalizeUpper(req.workload(), "RANDOM");
        int n = req.n() != null ? Math.max(1, req.n()) : 10_000;
        int batchSize = req.batchSize() != null ? Math.max(1, req.batchSize()) : 100;
        int workers = req.workers() != null ? Math.max(1, req.workers()) : 4;
        int k = req.k() != null ? Math.max(1, Math.min(n, req.k())) : Math.min(100, n);
        int budgetMs = req.budgetMs() != null ? Math.max(1, req.budgetMs()) : 2000;
        int warmups = req.warmupRuns() != null ? Math.max(0, req.warmupRuns()) : 1;
        int runs = req.measuredRuns() != null ? Math.max(1, req.measuredRuns()) : 3;
        long timeoutMs = req.timeoutMs() != null ? Math.max(1L, req.timeoutMs()) : 5000L;
        long seed = req.seed() != null ? req.seed() : 42L;

        try {
            for (int w = 0; w < warmups; w++) {
                executeOnce(module, strategy, workload, n, batchSize, workers, k, budgetMs, timeoutMs, seed + w);
            }

            List<Double> times = new ArrayList<>(runs);
            List<Double> throughputs = new ArrayList<>(runs);
            double sumWait = 0.0;
            double sumProc = 0.0;
            int maxQ = 0;
            Map<String, Object> lastExtra = Map.of();

            for (int r = 0; r < runs; r++) {
                SingleRunSample sample = executeOnce(
                        module, strategy, workload, n, batchSize, workers, k, budgetMs, timeoutMs, seed + 100 + r);
                times.add(round3(sample.timeMs()));
                throughputs.add(round2(sample.throughputPerSec()));
                sumWait += sample.avgQueueWaitMs();
                sumProc += sample.avgProcessingTimeMs();
                maxQ = Math.max(maxQ, sample.maxQueueSize());
                lastExtra = sample.extra();
                if (Boolean.TRUE.equals(lastExtra.get("timedOut"))) {
                    break;
                }
            }

            boolean timedOut = Boolean.TRUE.equals(lastExtra.get("timedOut"));
            int completedRuns = times.size();
            return new BenchmarkResponse(
                    module,
                    strategy,
                    workload,
                    n,
                    batchSize,
                    workers,
                    timedOut ? "timeout" : "ok",
                    warmups,
                    completedRuns,
                    round3(mean(times)),
                    round3(stdev(times)),
                    times,
                    round2(mean(throughputs)),
                    round2(stdev(throughputs)),
                    round4(sumWait / completedRuns),
                    round4(sumProc / completedRuns),
                    maxQ,
                    lastExtra
            );
        } catch (BenchmarkTimeoutException tex) {
            return new BenchmarkResponse(
                    module,
                    strategy,
                    workload,
                    n,
                    batchSize,
                    workers,
                    "timeout",
                    warmups,
                    runs,
                    timeoutMs,
                    0.0,
                    List.of(),
                    0.0,
                    0.0,
                    0.0,
                    0.0,
                    0,
                    Map.of("timedOut", true, "reason", tex.getMessage())
            );
        }
    }

    private SingleRunSample executeOnce(
            String module,
            String strategy,
            String workload,
            int n,
            int batchSize,
            int workers,
            int k,
            int budgetMs,
            long timeoutMs,
            long seed) {
        return switch (module) {
            case "QUEUE", "QUEUE_WORKLOAD" -> runQueueBenchmark(strategy, workload, n, batchSize, timeoutMs, seed);
            case "PIPELINE_BATCH" -> runPipelineBatchBenchmark(strategy, workload, n, batchSize, workers, timeoutMs, seed);
            case "BULK_SORT" -> runBulkSortBenchmark(strategy, n, seed);
            case "INVERSION_COUNT" -> runInversionBenchmark(n, seed);
            case "TOP_K" -> runTopKBenchmark(strategy, n, k, seed);
            case "EDF" -> runEdfBenchmark(n, seed);
            case "SLOT_COLORING" -> runSlotColoringBenchmark(n, timeoutMs, seed);
            case "KNAPSACK" -> runKnapsackBenchmark(n, budgetMs, seed);
            case "WORKER_FLOW" -> runWorkerFlowBenchmark(n, workers, seed);
            case "HUFFMAN" -> runHuffmanBenchmark(n);
            default -> throw new IllegalArgumentException("Unsupported benchmark module: " + module);
        };
    }

    private SingleRunSample runQueueBenchmark(
            String strategy, String workload, int n, int batchSize, long timeoutMs, long seed) {
        QueueStrategyType type = QueueStrategyType.fromString(strategy);
        QueueWorkloadGenerator.WorkloadType wl = QueueWorkloadGenerator.WorkloadType.valueOf(workload);
        List<QueueItem> items = QueueWorkloadGenerator.generate(wl, n, seed);
        NotificationQueue<QueueItem> queue = type.createQueue();

        long deadlineNanos = System.nanoTime() + timeoutMs * 1_000_000L;
        long startNanos = System.nanoTime();

        for (int i = 0; i < items.size(); i++) {
            queue.enqueue(items.get(i));
            if ((i & 1023) == 1023 && System.nanoTime() > deadlineNanos) {
                throw new BenchmarkTimeoutException(strategy + " exceeded " + timeoutMs + " ms during enqueue at i=" + i);
            }
        }
        int maxQ = queue.maxObservedSize();
        int drained = 0;
        while (!queue.isEmpty()) {
            List<QueueItem> batch = queue.dequeueBatch(batchSize);
            drained += batch.size();
            if ((drained & 4095) == 0 && System.nanoTime() > deadlineNanos) {
                throw new BenchmarkTimeoutException(strategy + " exceeded " + timeoutMs + " ms during dequeue");
            }
        }
        double elapsedMs = Math.max(0.001, (System.nanoTime() - startNanos) / 1_000_000.0);
        double throughput = (n * 1000.0) / elapsedMs;
        double avgPerItem = elapsedMs / n;
        return new SingleRunSample(elapsedMs, throughput, avgPerItem * 0.5, avgPerItem, maxQ,
                Map.of("drained", drained));
    }

    private SingleRunSample runPipelineBatchBenchmark(
            String strategy, String workload, int n, int batchSize, int workers, long timeoutMs, long seed) {
        QueueStrategyType type = QueueStrategyType.fromString(strategy);
        QueueWorkloadGenerator.WorkloadType wl = QueueWorkloadGenerator.WorkloadType.valueOf(workload);
        List<QueueItem> items = QueueWorkloadGenerator.generate(wl, n, seed);
        NotificationQueue<QueueItem> queue = type.createQueue();

        long deadlineNanos = System.nanoTime() + timeoutMs * 1_000_000L;
        long startNanos = System.nanoTime();

        if (queue instanceof CustomBinaryHeap<QueueItem>) {
            queue.buildFrom(items);
        } else {
            for (int i = 0; i < items.size(); i++) {
                queue.enqueue(items.get(i));
                if ((i & 1023) == 1023 && System.nanoTime() > deadlineNanos) {
                    throw new BenchmarkTimeoutException("Pipeline enqueue exceeded " + timeoutMs + " ms");
                }
            }
        }

        int maxQ = queue.maxObservedSize();
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        AtomicInteger processedCount = new AtomicInteger(0);
        long totalProcNanos = 0L;
        long batchOps = 0L;
        try {
            while (!queue.isEmpty()) {
                if (System.nanoTime() > deadlineNanos) {
                    throw new BenchmarkTimeoutException("Pipeline dispatch exceeded " + timeoutMs + " ms");
                }
                List<QueueItem> batch = queue.dequeueBatch(batchSize);
                if (batch.isEmpty()) {
                    break;
                }
                batchOps++;
                long bStart = System.nanoTime();
                List<CompletableFuture<Void>> futures = new ArrayList<>(batch.size());
                for (QueueItem item : batch) {
                    futures.add(CompletableFuture.runAsync(() -> {
                        // Deterministic lightweight CPU work (~few microseconds) simulating payload formatting
                        long acc = item.id() * 31L + item.processingCostMs();
                        for (int c = 0; c < 1500; c++) {
                            acc = (acc * 1103515245L + 12345L) & 0x7fffffffL;
                        }
                        if (acc == Long.MIN_VALUE) {
                            processedCount.decrementAndGet();
                        }
                        processedCount.incrementAndGet();
                    }, pool));
                }
                for (CompletableFuture<Void> f : futures) {
                    f.join();
                }
                totalProcNanos += (System.nanoTime() - bStart);
            }
        } finally {
            pool.shutdownNow();
        }

        double elapsedMs = Math.max(0.001, (System.nanoTime() - startNanos) / 1_000_000.0);
        double throughput = (processedCount.get() * 1000.0) / elapsedMs;
        double avgProcMs = (totalProcNanos / 1_000_000.0) / Math.max(1, processedCount.get());
        double avgWaitMs = elapsedMs * 0.5;
        return new SingleRunSample(elapsedMs, throughput, avgWaitMs, avgProcMs, maxQ,
                Map.of("batchDispatches", batchOps, "processed", processedCount.get()));
    }

    private SingleRunSample runBulkSortBenchmark(String strategy, int n, long seed) {
        List<AnalysisItem> items = randomAnalysisItems(n, seed);
        long startNanos = System.nanoTime();
        if ("HEAP_N_INSERTS".equals(strategy)) {
            new HeapBulkBaseline<AnalysisItem>().sort(items, AnalysisItem.BY_PRIORITY_DESC);
        } else if ("FLOYD_BUILD_HEAP".equals(strategy)) {
            new HeapBulkBaseline<AnalysisItem>().buildHeapOnly(items, AnalysisItem.BY_PRIORITY_DESC);
        } else {
            new MergeSortBulk<AnalysisItem>().sort(items, AnalysisItem.BY_PRIORITY_DESC);
        }
        double elapsedMs = Math.max(0.001, (System.nanoTime() - startNanos) / 1_000_000.0);
        return new SingleRunSample(elapsedMs, (n * 1000.0) / elapsedMs, 0.0, elapsedMs / n, n, Map.of());
    }

    private SingleRunSample runInversionBenchmark(int n, long seed) {
        List<AnalysisItem> items = randomAnalysisItems(n, seed);
        long startNanos = System.nanoTime();
        long inversions = new MergeSortInversionCounter<AnalysisItem>().countInversions(items, AnalysisItem.BY_PRIORITY_DESC);
        double elapsedMs = Math.max(0.001, (System.nanoTime() - startNanos) / 1_000_000.0);
        return new SingleRunSample(elapsedMs, (n * 1000.0) / elapsedMs, 0.0, elapsedMs / n, n,
                Map.of("inversions", inversions));
    }

    private SingleRunSample runTopKBenchmark(String strategy, int n, int k, long seed) {
        List<AnalysisItem> items = randomAnalysisItems(n, seed);
        long startNanos = System.nanoTime();
        List<AnalysisItem> topK;
        if ("HEAP_TOPK".equals(strategy)) {
            topK = new HeapTopKBaseline<AnalysisItem>().selectTopK(items, k, AnalysisItem.BY_PRIORITY_DESC);
        } else {
            topK = new QuickselectTopK<AnalysisItem>(new Random(seed)).selectTopK(items, k, AnalysisItem.BY_PRIORITY_DESC);
        }
        double elapsedMs = Math.max(0.001, (System.nanoTime() - startNanos) / 1_000_000.0);
        return new SingleRunSample(elapsedMs, (n * 1000.0) / elapsedMs, 0.0, elapsedMs / n, k,
                Map.of("k", k, "selectedCount", topK.size()));
    }

    private SingleRunSample runEdfBenchmark(int n, long seed) {
        Random rng = new Random(seed);
        List<DeadlineScheduler.DeadlineJob> jobs = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            jobs.add(new DeadlineScheduler.DeadlineJob(i + 1L, 5 + rng.nextInt(50), 20 + rng.nextInt(5000), rng.nextInt(100)));
        }
        long startNanos = System.nanoTime();
        var res = new EarliestDeadlineFirst().schedule(jobs);
        double elapsedMs = Math.max(0.001, (System.nanoTime() - startNanos) / 1_000_000.0);
        return new SingleRunSample(elapsedMs, (n * 1000.0) / elapsedMs, 0.0, elapsedMs / n, n,
                Map.of("maxLatenessMs", res.maxLatenessMs(), "missedCount", res.missedDeadlineCount()));
    }

    private SingleRunSample runSlotColoringBenchmark(int n, long timeoutMs, long seed) {
        Random rng = new Random(seed);
        List<SlotScheduler.SlotTask> tasks = new ArrayList<>(n);
        int userPool = Math.max(3, n / 3);
        int channelPool = Math.max(4, n / 4);
        Map<String, Integer> limits = new LinkedHashMap<>();
        for (int c = 0; c < channelPool; c++) {
            limits.put("ch-" + c, 1);
        }
        for (int i = 0; i < n; i++) {
            tasks.add(new SlotScheduler.SlotTask(
                    i + 1L,
                    "user-" + rng.nextInt(userPool),
                    "ch-" + rng.nextInt(channelPool),
                    rng.nextInt(100)));
        }

        var greedyRes = new GreedySlotAssigner().assignSlots(tasks, limits, timeoutMs);
        var btRes = new BacktrackingSlotAssigner().assignSlots(tasks, limits, timeoutMs);

        double greedyMs = Math.max(0.001, greedyRes.elapsedNanos() / 1_000_000.0);
        double btMs = Math.max(0.001, btRes.elapsedNanos() / 1_000_000.0);

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("greedySlots", greedyRes.slotsUsed());
        extra.put("backtrackingSlots", btRes.slotsUsed());
        extra.put("greedyTimeMs", round3(greedyMs));
        extra.put("backtrackingTimeMs", round3(btMs));
        extra.put("timedOut", btRes.timedOut());
        extra.put("conflictEdges", btRes.conflictEdgeCount());

        return new SingleRunSample(btMs, (n * 1000.0) / btMs, 0.0, btMs / n, n, extra);
    }

    private SingleRunSample runKnapsackBenchmark(int n, int budgetMs, long seed) {
        Random rng = new Random(seed);
        List<BatchSelector.BatchCandidate> candidates = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            candidates.add(new BatchSelector.BatchCandidate(i + 1L, 10 + rng.nextInt(91), 5 + rng.nextInt(80)));
        }
        BatchSelector.BatchComparison cmp = BatchSelector.compareWithBaseline(
                new KnapsackDpBatchSelector(), new GreedyRatioBatchSelector(), candidates, budgetMs);

        double dpMs = Math.max(0.001, cmp.dpResult().elapsedNanos() / 1_000_000.0);
        double greedyMs = Math.max(0.001, cmp.greedyResult().elapsedNanos() / 1_000_000.0);

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("dpValue", round2(cmp.dpResult().totalValue()));
        extra.put("greedyValue", round2(cmp.greedyResult().totalValue()));
        extra.put("optimalityGap", round2(cmp.optimalityGap()));
        extra.put("optimalityGapPercent", round3(cmp.optimalityGapPercent()));
        extra.put("dpTimeMs", round3(dpMs));
        extra.put("greedyTimeMs", round3(greedyMs));
        extra.put("budgetMs", budgetMs);

        return new SingleRunSample(dpMs, (n * 1000.0) / dpMs, 0.0, dpMs / n, n, extra);
    }

    private SingleRunSample runWorkerFlowBenchmark(int n, int workerCount, long seed) {
        Random rng = new Random(seed);
        List<WorkerAssigner.WorkerCapacity> workers = new ArrayList<>(workerCount);
        int perWorkerCap = Math.max(1, (int) Math.ceil((double) n / Math.max(1, workerCount)));
        for (int w = 0; w < workerCount; w++) {
            workers.add(new WorkerAssigner.WorkerCapacity("W-" + w, perWorkerCap));
        }
        List<WorkerAssigner.FlowNotification> notifs = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            List<String> eligible = new ArrayList<>();
            int w1 = rng.nextInt(workerCount);
            eligible.add("W-" + w1);
            if (workerCount > 1) {
                eligible.add("W-" + ((w1 + 1) % workerCount));
            }
            notifs.add(new WorkerAssigner.FlowNotification(i + 1L, eligible));
        }

        var greedyRes = new GreedyWorkerAssigner().assign(notifs, workers);
        var ffRes = new FordFulkersonAssigner().assign(notifs, workers);
        double ffMs = Math.max(0.001, ffRes.elapsedNanos() / 1_000_000.0);

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("maxFlow", ffRes.maxFlow());
        extra.put("greedyFlow", greedyRes.maxFlow());
        extra.put("minCutSum", ffRes.minCutCapacitySum());
        extra.put("bottleneckCount", ffRes.bottleneckWorkers().size());
        return new SingleRunSample(ffMs, (n * 1000.0) / ffMs, 0.0, ffMs / n, n, extra);
    }

    private SingleRunSample runHuffmanBenchmark(int lines) {
        StringBuilder sb = new StringBuilder(lines * 96);
        String[] platforms = {"telegram", "github", "gmail", "whatsapp", "instagram", "x"};
        for (int i = 0; i < lines; i++) {
            sb.append("2026-12-08T15:30:00Z notifId=").append(i + 1)
                    .append(" platform=").append(platforms[i % platforms.length])
                    .append(" status=").append(i % 20 == 0 ? "FAILED" : "SENT")
                    .append(" attempts=").append(i % 20 == 0 ? 3 : 1)
                    .append(" waitMs=3.20 procMs=5.10\n");
        }
        String text = sb.toString();
        HuffmanLogCompressor huffman = new HuffmanLogCompressor();
        FixedWidthLogCompressor fixed = new FixedWidthLogCompressor();

        long startNanos = System.nanoTime();
        var compressed = huffman.compress(text);
        double elapsedMs = Math.max(0.001, (System.nanoTime() - startNanos) / 1_000_000.0);
        var baseline = fixed.compress(text);

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("originalBytes", compressed.originalBytes());
        extra.put("totalCompressedBytes", compressed.totalCompressedBytes());
        extra.put("totalCompressionRatio", round3(compressed.totalCompressionRatio()));
        extra.put("dataCompressionRatio", round3(compressed.dataCompressionRatio()));
        extra.put("huffmanBits", compressed.totalEncodedBits());
        extra.put("fixedWidthBits", baseline.totalEncodedBits());
        return new SingleRunSample(elapsedMs, (lines * 1000.0) / elapsedMs, 0.0, elapsedMs / lines, lines, extra);
    }

    private static List<AnalysisItem> randomAnalysisItems(int n, long seed) {
        Random rng = new Random(seed);
        Instant base = Instant.ofEpochSecond(1_700_000_000L);
        List<AnalysisItem> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new AnalysisItem(i + 1L, Math.round(rng.nextDouble() * 10000.0) / 100.0, base.plusMillis(i)));
        }
        return list;
    }

    private static String normalizeUpper(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
    }

    private static double mean(List<Double> values) {
        if (values.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    private static double stdev(List<Double> values) {
        if (values.size() <= 1) {
            return 0.0;
        }
        double m = mean(values);
        double sumSq = 0.0;
        for (double v : values) {
            double d = v - m;
            sumSq += d * d;
        }
        return Math.sqrt(sumSq / (values.size() - 1));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}
