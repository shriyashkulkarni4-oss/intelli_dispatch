package com.intellidispatch.scheduler;

import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationStatus;
import com.intellidispatch.queue.NotificationQueue;
import com.intellidispatch.queue.QueueItem;
import com.intellidispatch.queue.QueueStrategyType;
import com.intellidispatch.repository.NotificationRepository;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring service wrapping pure-Java {@link NotificationQueue} implementations for Stage 5
 * ({@code PRIORITIZED -> QUEUED}).
 */
@Service
public class QueueService {

    private static final Logger log = LoggerFactory.getLogger(QueueService.class);

    public record QueueStatusResponse(
            String activeStrategy,
            List<String> availableStrategies,
            int queuedCount,
            int maxObservedSize,
            long totalEnqueued,
            long totalDequeued,
            QueueItem topItem,
            Map<NotificationStatus, Long> statusCounts
    ) {
    }

    private final NotificationRepository repository;
    private final Object switchLock = new Object();
    private volatile QueueStrategyType activeStrategy;
    private volatile NotificationQueue<QueueItem> activeQueue;
    private final AtomicLong totalEnqueued = new AtomicLong(0);
    private final AtomicLong totalDequeued = new AtomicLong(0);

    public QueueService(
            NotificationRepository repository,
            @Value("${intellidispatch.queue.strategy:CUSTOM_BINARY_HEAP}") String initialStrategy) {
        this.repository = repository;
        this.activeStrategy = QueueStrategyType.fromString(initialStrategy);
        this.activeQueue = this.activeStrategy.createQueue();
    }

    @Transactional
    public QueueItem enqueueNotification(Notification notification) {
        QueueItem item = toQueueItem(notification);
        notification.setStatus(NotificationStatus.QUEUED);
        repository.save(notification);
        synchronized (switchLock) {
            activeQueue.enqueue(item);
        }
        totalEnqueued.incrementAndGet();
        return item;
    }

    @Transactional
    public int enqueueAllPrioritized() {
        List<Notification> pending = repository.findByStatusOrderByCreatedAtAsc(NotificationStatus.PRIORITIZED);
        if (pending.isEmpty()) {
            return 0;
        }
        List<QueueItem> items = new ArrayList<>(pending.size());
        for (Notification n : pending) {
            n.setStatus(NotificationStatus.QUEUED);
            items.add(toQueueItem(n));
        }
        repository.saveAll(pending);

        synchronized (switchLock) {
            if (activeQueue.isEmpty()) {
                activeQueue.buildFrom(items);
            } else {
                for (QueueItem item : items) {
                    activeQueue.enqueue(item);
                }
            }
        }
        totalEnqueued.addAndGet(items.size());
        log.info("Enqueued {} prioritized notifications into strategy={}", items.size(), activeStrategy);
        return items.size();
    }

    public List<QueueItem> dequeueBatch(int batchSize) {
        List<QueueItem> batch;
        synchronized (switchLock) {
            batch = activeQueue.dequeueBatch(batchSize);
        }
        totalDequeued.addAndGet(batch.size());
        return batch;
    }

    public QueueStatusResponse switchStrategy(String strategyName) {
        QueueStrategyType nextType = QueueStrategyType.fromString(strategyName);
        synchronized (switchLock) {
            if (nextType != activeStrategy) {
                List<QueueItem> existing = activeQueue.dequeueBatch(activeQueue.size());
                NotificationQueue<QueueItem> replacement = nextType.createQueue();
                if (!existing.isEmpty()) {
                    replacement.buildFrom(existing);
                }
                this.activeStrategy = nextType;
                this.activeQueue = replacement;
                log.info("Switched queue strategy to {} (migrated {} items)", nextType, existing.size());
            }
        }
        return getStatus();
    }

    @Transactional(readOnly = true)
    public QueueStatusResponse getStatus() {
        int size;
        int maxObserved;
        QueueItem top;
        String strategyName;
        synchronized (switchLock) {
            strategyName = activeStrategy.name();
            size = activeQueue.size();
            maxObserved = activeQueue.maxObservedSize();
            top = activeQueue.peek();
        }
        Map<NotificationStatus, Long> counts = new EnumMap<>(NotificationStatus.class);
        for (NotificationStatus st : NotificationStatus.values()) {
            counts.put(st, repository.countByStatus(st));
        }
        return new QueueStatusResponse(
                strategyName,
                List.of("FIFO", "SORTED_LIST", "HEAP_PRIORITY_QUEUE", "CUSTOM_BINARY_HEAP"),
                size,
                maxObserved,
                totalEnqueued.get(),
                totalDequeued.get(),
                top,
                counts
        );
    }

    public void resetInMemoryQueue() {
        synchronized (switchLock) {
            activeQueue.clear();
            totalEnqueued.set(0);
            totalDequeued.set(0);
        }
    }

    private static QueueItem toQueueItem(Notification n) {
        return new QueueItem(
                n.getId(),
                n.getPriorityScore(),
                n.getCreatedAt(),
                n.getProcessingCostMs(),
                n.getChannel(),
                n.getRecipientUser()
        );
    }
}
