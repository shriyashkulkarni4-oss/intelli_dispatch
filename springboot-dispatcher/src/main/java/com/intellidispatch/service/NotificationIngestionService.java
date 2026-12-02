package com.intellidispatch.service;

import com.intellidispatch.model.BulkIngestionResponse;
import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.model.NotificationStatus;
import com.intellidispatch.repository.NotificationRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates Stages 2-4: O(1) deduplication, normalization, persistence as {@code RECEIVED},
 * ML priority scoring via {@link PriorityClient}, and transition to {@code PRIORITIZED}.
 */
@Service
public class NotificationIngestionService {

    private static final Logger log = LoggerFactory.getLogger(NotificationIngestionService.class);

    private final NotificationRepository notificationRepository;
    private final DeduplicationService deduplicationService;
    private final NotificationNormalizer normalizer;
    private final PriorityClient priorityClient;

    public NotificationIngestionService(
            NotificationRepository notificationRepository,
            DeduplicationService deduplicationService,
            NotificationNormalizer normalizer,
            PriorityClient priorityClient) {
        this.notificationRepository = notificationRepository;
        this.deduplicationService = deduplicationService;
        this.normalizer = normalizer;
        this.priorityClient = priorityClient;
    }

    @Transactional
    public NotificationResponse ingestSingle(NotificationRequest request) {
        String platform = DeduplicationService.normalizePlatform(request.getPlatform());
        String externalId = request.getExternalId();

        if (!deduplicationService.registerIfUnique(platform, externalId)) {
            Notification existing = notificationRepository
                    .findByPlatformAndExternalId(platform, externalId.trim())
                    .orElse(null);
            log.info("Dropped duplicate notification platform={} externalId={}", platform, externalId);
            if (existing != null) {
                return NotificationResponse.from(existing, true, false);
            }
            Notification placeholder = normalizer.normalize(request);
            return NotificationResponse.from(placeholder, true, false);
        }

        Notification received = normalizer.normalize(request);
        Notification saved = notificationRepository.save(received);

        PriorityClient.PriorityResult priorityResult = priorityClient.predict(saved);
        saved.setPriorityScore(priorityResult.score());
        saved.setPrioritizedAt(Instant.now());
        saved.setStatus(NotificationStatus.PRIORITIZED);
        Notification prioritized = notificationRepository.save(saved);

        log.info("Ingested notification id={} platform={} status={} score={}",
                prioritized.getId(), prioritized.getPlatform(), prioritized.getStatus(), prioritized.getPriorityScore());
        return NotificationResponse.from(prioritized, false, priorityResult.fallbackUsed());
    }

    @Transactional
    public BulkIngestionResponse ingestBulk(List<NotificationRequest> requests) {
        List<Notification> uniqueToPersist = new ArrayList<>();
        int duplicatesDropped = 0;

        for (NotificationRequest req : requests) {
            String platform = DeduplicationService.normalizePlatform(req.getPlatform());
            if (!deduplicationService.registerIfUnique(platform, req.getExternalId())) {
                duplicatesDropped++;
                continue;
            }
            uniqueToPersist.add(normalizer.normalize(req));
        }

        if (uniqueToPersist.isEmpty()) {
            log.info("Bulk ingestion submitted={} accepted=0 duplicatesDropped={}", requests.size(), duplicatesDropped);
            return new BulkIngestionResponse(requests.size(), 0, duplicatesDropped, false, List.of());
        }

        List<Notification> savedList = notificationRepository.saveAll(uniqueToPersist);
        PriorityClient.BatchPriorityResult batchResult = priorityClient.predictBatch(savedList);
        Instant now = Instant.now();

        for (int i = 0; i < savedList.size(); i++) {
            Notification n = savedList.get(i);
            n.setPriorityScore(batchResult.scores().get(i));
            n.setPrioritizedAt(now);
            n.setStatus(NotificationStatus.PRIORITIZED);
        }
        List<Notification> prioritizedList = notificationRepository.saveAll(savedList);

        List<NotificationResponse> responses = prioritizedList.stream()
                .map(n -> NotificationResponse.from(n, false, batchResult.fallbackUsed()))
                .toList();

        log.info("Bulk ingestion submitted={} accepted={} duplicatesDropped={} fallback={}",
                requests.size(), prioritizedList.size(), duplicatesDropped, batchResult.fallbackUsed());
        return new BulkIngestionResponse(
                requests.size(),
                prioritizedList.size(),
                duplicatesDropped,
                batchResult.fallbackUsed(),
                responses
        );
    }

    @Transactional(readOnly = true)
    public Optional<NotificationResponse> findById(Long id) {
        return notificationRepository.findById(id).map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listRecent() {
        return notificationRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(NotificationResponse::from)
                .toList();
    }
}
