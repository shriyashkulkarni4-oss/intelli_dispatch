package com.intellidispatch.delivery;

import com.intellidispatch.delivery.*;
import com.intellidispatch.metrics.MetricsService;
import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.model.NotificationStatus;
import com.intellidispatch.queue.QueueItem;
import com.intellidispatch.repository.NotificationRepository;
import com.intellidispatch.scheduler.QueueService;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Stage 11 &amp; 12 Delivery Engine: fixed thread pool, configurable batch sizes
 * ({@code 1, 100, 500, 1000}), simulated latency and failure rate, retry limit,
 * failure isolation, SSE emission, and optional Telegram outbound delivery.
 */
@Service
public class DeliveryService {

    private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

    public record DispatchBatchResult(
            int workerCount,
            int batchSizeRequested,
            int dispatched,
            int sent,
            int failed,
            int totalAttempts,
            long elapsedMs,
            List<NotificationResponse> processedItems
    ) {
    }

    private final QueueService queueService;
    private final NotificationRepository repository;
    private final DeliveryProperties properties;
    private final SseReceiverService sseReceiverService;
    private final TelegramOutboundClient telegramOutboundClient;
    private final MetricsService metricsService;

    private final Object poolLock = new Object();
    private ExecutorService workerPool;
    private int currentPoolSize;
    private volatile DeliveryAttemptSimulator attemptSimulator;

    @Autowired
    public DeliveryService(
            QueueService queueService,
            NotificationRepository repository,
            DeliveryProperties properties,
            SseReceiverService sseReceiverService,
            TelegramOutboundClient telegramOutboundClient,
            MetricsService metricsService) {
        this.queueService = queueService;
        this.repository = repository;
        this.properties = properties;
        this.sseReceiverService = sseReceiverService;
        this.telegramOutboundClient = telegramOutboundClient;
        this.metricsService = metricsService;
        this.currentPoolSize = properties.getWorkerCount();
        this.workerPool = createPool(this.currentPoolSize);
        this.attemptSimulator = defaultSimulator();
    }

    private DeliveryAttemptSimulator defaultSimulator() {
        return (notification, attemptNumber) -> {
            long latency = properties.getSimulatedLatencyMs();
            if (latency > 0) {
                Thread.sleep(latency);
            }
            double failRate = properties.getFailureRate();
            if (failRate > 0.0 && ThreadLocalRandom.current().nextDouble() < failRate) {
                throw new IllegalStateException("Simulated delivery failure (failureRate=" + failRate + ")");
            }
        };
    }

    public void setAttemptSimulator(DeliveryAttemptSimulator customSimulator) {
        this.attemptSimulator = customSimulator != null ? customSimulator : defaultSimulator();
    }

    public void resetAttemptSimulator() {
        this.attemptSimulator = defaultSimulator();
    }

    public void updateConfiguration(
            Integer workerCount,
            Integer batchSize,
            Integer maxRetries,
            Long simulatedLatencyMs,
            Double failureRate,
            Boolean telegramOutboundEnabled) {
        if (batchSize != null) {
            properties.setBatchSize(batchSize);
        }
        if (maxRetries != null) {
            properties.setMaxRetries(maxRetries);
        }
        if (simulatedLatencyMs != null) {
            properties.setSimulatedLatencyMs(simulatedLatencyMs);
        }
        if (failureRate != null) {
            properties.setFailureRate(failureRate);
        }
        if (telegramOutboundEnabled != null) {
            properties.setTelegramOutboundEnabled(telegramOutboundEnabled);
        }
        if (workerCount != null && workerCount >= 1) {
            properties.setWorkerCount(workerCount);
            synchronized (poolLock) {
                if (workerCount != currentPoolSize) {
                    ExecutorService old = workerPool;
                    workerPool = createPool(workerCount);
                    currentPoolSize = workerCount;
                    old.shutdown();
                    log.info("Reconfigured delivery worker pool to {} threads", workerCount);
                }
            }
        }
    }

    public DispatchBatchResult dispatchNextBatch() {
        return dispatchBatch(properties.getBatchSize());
    }

    public DispatchBatchResult dispatchBatch(int requestedBatchSize) {
        int batchLimit = Math.max(1, requestedBatchSize);
        long startMs = System.currentTimeMillis();

        List<QueueItem> dequeued = queueService.dequeueBatch(batchLimit);
        if (dequeued.isEmpty()) {
            return new DispatchBatchResult(
                    properties.getWorkerCount(), batchLimit, 0, 0, 0, 0, 0L, List.of());
        }

        List<Long> ids = dequeued.stream().map(QueueItem::id).toList();
        Map<Long, Notification> byId = new LinkedHashMap<>();
        for (Notification n : repository.findAllById(ids)) {
            n.setStatus(NotificationStatus.PROCESSING);
            byId.put(n.getId(), n);
        }
        repository.saveAll(byId.values());

        ExecutorService pool;
        int activeWorkers;
        synchronized (poolLock) {
            pool = this.workerPool;
            activeWorkers = this.currentPoolSize;
        }

        AtomicInteger sentCount = new AtomicInteger(0);
        AtomicInteger failedCount = new AtomicInteger(0);
        AtomicInteger totalAttempts = new AtomicInteger(0);

        List<CompletableFuture<NotificationResponse>> futures = new ArrayList<>(dequeued.size());
        for (QueueItem item : dequeued) {
            Notification entity = byId.get(item.id());
            if (entity == null) {
                continue;
            }
            futures.add(CompletableFuture.supplyAsync(
                    () -> processOneIsolated(entity, sentCount, failedCount, totalAttempts), pool));
        }

        List<NotificationResponse> processed = new ArrayList<>(futures.size());
        for (CompletableFuture<NotificationResponse> f : futures) {
            processed.add(f.join());
        }

        long elapsedMs = System.currentTimeMillis() - startMs;
        log.info("Dispatched batch size={} workers={} sent={} failed={} attempts={} elapsedMs={}",
                processed.size(), activeWorkers, sentCount.get(), failedCount.get(), totalAttempts.get(), elapsedMs);

        return new DispatchBatchResult(
                activeWorkers,
                batchLimit,
                processed.size(),
                sentCount.get(),
                failedCount.get(),
                totalAttempts.get(),
                elapsedMs,
                processed
        );
    }

    public DispatchBatchResult dispatchAllQueued() {
        long startMs = System.currentTimeMillis();
        int totalDispatched = 0;
        int totalSent = 0;
        int totalFailed = 0;
        int totalAttempts = 0;
        List<NotificationResponse> allProcessed = new ArrayList<>();

        while (true) {
            DispatchBatchResult batch = dispatchNextBatch();
            if (batch.dispatched() == 0) {
                break;
            }
            totalDispatched += batch.dispatched();
            totalSent += batch.sent();
            totalFailed += batch.failed();
            totalAttempts += batch.totalAttempts();
            allProcessed.addAll(batch.processedItems());
        }

        return new DispatchBatchResult(
                properties.getWorkerCount(),
                properties.getBatchSize(),
                totalDispatched,
                totalSent,
                totalFailed,
                totalAttempts,
                System.currentTimeMillis() - startMs,
                allProcessed
        );
    }

    private NotificationResponse processOneIsolated(
            Notification notification,
            AtomicInteger sentCount,
            AtomicInteger failedCount,
            AtomicInteger totalAttempts) {
        int maxAttempts = Math.max(1, properties.getMaxRetries());
        String lastError = null;
        boolean delivered = false;
        Instant waitAnchor = notification.getPrioritizedAt() != null
                ? notification.getPrioritizedAt()
                : notification.getCreatedAt();
        double queueWaitMs = waitAnchor != null
                ? Math.max(0.0, Duration.between(waitAnchor, Instant.now()).toNanos() / 1_000_000.0)
                : 0.0;
        long procStartNanos = System.nanoTime();

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            notification.setAttempts(notification.getAttempts() + 1);
            totalAttempts.incrementAndGet();
            try {
                attemptSimulator.attempt(notification, attempt);
                delivered = true;
                break;
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                lastError = "Interrupted during delivery attempt " + attempt;
                break;
            } catch (Exception ex) {
                lastError = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                log.debug("Delivery attempt {}/{} failed for id={}: {}", attempt, maxAttempts, notification.getId(), lastError);
            }
        }

        notification.setProcessedAt(Instant.now());
        if (delivered) {
            notification.setStatus(NotificationStatus.SENT);
            notification.setFailureReason(null);
            sentCount.incrementAndGet();
        } else {
            notification.setStatus(NotificationStatus.FAILED);
            notification.setFailureReason(truncate(lastError, 500));
            failedCount.incrementAndGet();
        }

        Notification saved = repository.save(notification);
        double processingTimeMs = (System.nanoTime() - procStartNanos) / 1_000_000.0;
        metricsService.recordDeliveryOutcome(saved, queueWaitMs, processingTimeMs);
        if (delivered) {
            telegramOutboundClient.sendNotification(saved);
        }
        NotificationResponse response = NotificationResponse.from(saved);
        sseReceiverService.publishProcessed(response);
        return response;
    }

    private static ExecutorService createPool(int workers) {
        AtomicInteger threadNum = new AtomicInteger(1);
        return Executors.newFixedThreadPool(workers, r -> {
            Thread t = new Thread(r, "delivery-worker-" + threadNum.getAndIncrement());
            t.setDaemon(true);
            return t;
        });
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return "Delivery failed";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    @PreDestroy
    public void shutdown() {
        synchronized (poolLock) {
            if (workerPool != null) {
                workerPool.shutdownNow();
            }
        }
    }
}
