package com.intellidispatch.metrics;

import com.intellidispatch.compression.FixedWidthLogCompressor;
import com.intellidispatch.compression.HuffmanLogCompressor;
import com.intellidispatch.compression.LogCompressor;
import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationStatus;
import com.intellidispatch.model.ProcessingLogEntry;
import com.intellidispatch.repository.ProcessingLogRepository;
import com.intellidispatch.scheduler.QueueService;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.DoubleAdder;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Stage 13 Metrics &amp; Log Compression Service.
 * Tracks throughput, average queue wait, average processing time, max queue size,
 * success/failed counts, persists structured processing logs, and compresses them
 * via {@link HuffmanLogCompressor}.
 */
@Service
public class MetricsService {

    public record MetricsSnapshot(
            long totalProcessed,
            long sentCount,
            long failedCount,
            double throughputPerSec,
            double avgQueueWaitMs,
            double avgProcessingTimeMs,
            int maxQueueSize,
            String activeQueueStrategy,
            long storedLogCount,
            double lastCompressionRatio
    ) {
    }

    public record LogCompressionReport(
            int logEntriesCompressed,
            int originalBytes,
            int compressedDataBytes,
            int headerBytes,
            int totalCompressedBytes,
            long huffmanEncodedBits,
            long fixedWidthBaselineBits,
            double dataCompressionRatio,
            double totalCompressionRatio,
            double spaceSavingsPercent,
            boolean roundtripVerified
    ) {
    }

    private final ProcessingLogRepository logRepository;
    private final QueueService queueService;
    private final HuffmanLogCompressor huffmanCompressor = new HuffmanLogCompressor();
    private final FixedWidthLogCompressor fixedWidthCompressor = new FixedWidthLogCompressor();

    private final AtomicLong totalProcessed = new AtomicLong(0);
    private final AtomicLong sentCount = new AtomicLong(0);
    private final AtomicLong failedCount = new AtomicLong(0);
    private final DoubleAdder sumQueueWaitMs = new DoubleAdder();
    private final DoubleAdder sumProcessingTimeMs = new DoubleAdder();
    private final AtomicLong firstProcessedEpochNanos = new AtomicLong(0);
    private final AtomicLong lastProcessedEpochNanos = new AtomicLong(0);
    private volatile double lastCompressionRatio = 1.0;

    public MetricsService(ProcessingLogRepository logRepository, QueueService queueService) {
        this.logRepository = logRepository;
        this.queueService = queueService;
    }

    public void recordDeliveryOutcome(Notification n, double queueWaitMs, double processingTimeMs) {
        long nowNanos = System.nanoTime();
        firstProcessedEpochNanos.compareAndSet(0L, nowNanos);
        lastProcessedEpochNanos.set(nowNanos);

        totalProcessed.incrementAndGet();
        if (n.getStatus() == NotificationStatus.SENT) {
            sentCount.incrementAndGet();
        } else if (n.getStatus() == NotificationStatus.FAILED) {
            failedCount.incrementAndGet();
        }
        sumQueueWaitMs.add(Math.max(0.0, queueWaitMs));
        sumProcessingTimeMs.add(Math.max(0.0, processingTimeMs));

        ProcessingLogEntry entry = new ProcessingLogEntry(
                n.getId(),
                n.getPlatform(),
                n.getStatus(),
                n.getAttempts(),
                Math.max(0.0, queueWaitMs),
                Math.max(0.0, processingTimeMs),
                n.getFailureReason(),
                Instant.now()
        );
        logRepository.save(entry);
    }

    public MetricsSnapshot getSnapshot() {
        long count = totalProcessed.get();
        double avgWait = count == 0 ? 0.0 : sumQueueWaitMs.sum() / count;
        double avgProc = count == 0 ? 0.0 : sumProcessingTimeMs.sum() / count;

        long first = firstProcessedEpochNanos.get();
        long last = lastProcessedEpochNanos.get();
        double elapsedSec = (first == 0L || last <= first) ? 0.0 : (last - first) / 1_000_000_000.0;
        double throughput = count == 0 ? 0.0 : (elapsedSec > 0.001 ? count / elapsedSec : count);

        QueueService.QueueStatusResponse qStatus = queueService.getStatus();
        return new MetricsSnapshot(
                count,
                sentCount.get(),
                failedCount.get(),
                round2(throughput),
                round2(avgWait),
                round2(avgProc),
                qStatus.maxObservedSize(),
                qStatus.activeStrategy(),
                logRepository.count(),
                round2(lastCompressionRatio)
        );
    }

    public List<ProcessingLogEntry> recentLogs() {
        return logRepository.findTop200ByOrderByLoggedAtDesc();
    }

    public LogCompressionReport compressStoredLogs() {
        List<ProcessingLogEntry> entries = logRepository.findAll();
        if (entries.isEmpty()) {
            return new LogCompressionReport(0, 0, 0, 0, 0, 0L, 0L, 1.0, 1.0, 0.0, true);
        }
        String joined = entries.stream()
                .map(ProcessingLogEntry::toLogLine)
                .collect(Collectors.joining("\n"));

        LogCompressor.CompressedPayload huff = huffmanCompressor.compress(joined);
        LogCompressor.CompressedPayload baseline = fixedWidthCompressor.compress(joined);
        String decoded = huffmanCompressor.decompress(huff);
        boolean roundtripOk = joined.equals(decoded);

        this.lastCompressionRatio = huff.totalCompressionRatio();
        double savingsPct = huff.originalBytes() == 0 ? 0.0
                : (1.0 - ((double) huff.totalCompressedBytes() / huff.originalBytes())) * 100.0;

        return new LogCompressionReport(
                entries.size(),
                huff.originalBytes(),
                huff.compressedDataBytes(),
                huff.headerBytes(),
                huff.totalCompressedBytes(),
                huff.totalEncodedBits(),
                baseline.totalEncodedBits(),
                round2(huff.dataCompressionRatio()),
                round2(huff.totalCompressionRatio()),
                round2(savingsPct),
                roundtripOk
        );
    }

    public void resetMetrics() {
        totalProcessed.set(0);
        sentCount.set(0);
        failedCount.set(0);
        sumQueueWaitMs.reset();
        sumProcessingTimeMs.reset();
        firstProcessedEpochNanos.set(0);
        lastProcessedEpochNanos.set(0);
        lastCompressionRatio = 1.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
