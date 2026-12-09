package com.intellidispatch.service;

import com.intellidispatch.delivery.SseReceiverService;
import com.intellidispatch.model.BulkIngestionResponse;
import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.model.NotificationStatus;
import com.intellidispatch.repository.NotificationRepository;
import com.intellidispatch.scheduler.QueueService;
import com.intellidispatch.service.AiMessageAnalyzerService.AiRatingResult;
import com.intellidispatch.service.UserAvailabilityService.DaaInsightsReport;
import com.intellidispatch.service.UserAvailabilityService.RankedNotificationResponse;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates Stages 2-4: O(1) deduplication, normalization, optional AI urgency/deadline
 * rating via {@link AiMessageAnalyzerService}, priority scoring, H2 + Firebase persistence.
 */
@Service
public class NotificationIngestionService {

    private static final Logger log = LoggerFactory.getLogger(NotificationIngestionService.class);

    private final NotificationRepository notificationRepository;
    private final DeduplicationService deduplicationService;
    private final NotificationNormalizer normalizer;
    private final PriorityClient priorityClient;
    private final UserAvailabilityService availabilityService;
    private final SseReceiverService sseReceiverService;
    private final QueueService queueService;
    private final AiMessageAnalyzerService aiAnalyzerService;
    private final FirebaseSyncService firebaseSyncService;

    @Autowired
    public NotificationIngestionService(
            NotificationRepository notificationRepository,
            DeduplicationService deduplicationService,
            NotificationNormalizer normalizer,
            PriorityClient priorityClient,
            UserAvailabilityService availabilityService,
            SseReceiverService sseReceiverService,
            QueueService queueService,
            AiMessageAnalyzerService aiAnalyzerService,
            FirebaseSyncService firebaseSyncService) {
        this.notificationRepository = notificationRepository;
        this.deduplicationService = deduplicationService;
        this.normalizer = normalizer;
        this.priorityClient = priorityClient;
        this.availabilityService = availabilityService;
        this.sseReceiverService = sseReceiverService;
        this.queueService = queueService;
        this.aiAnalyzerService = aiAnalyzerService;
        this.firebaseSyncService = firebaseSyncService;
    }

    @PostConstruct
    public void restoreFromFirebaseIfEmpty() {
        if (notificationRepository.count() > 0 || !firebaseSyncService.isConfigured()) {
            return;
        }
        List<Notification> restored = firebaseSyncService.fetchAllNotifications();
        if (!restored.isEmpty()) {
            List<Notification> saved = notificationRepository.saveAll(restored);
            for (Notification n : saved) {
                deduplicationService.registerIfUnique(n.getPlatform(), n.getExternalId());
            }
            log.info("Restored {} notifications from Firebase RTDB", saved.size());
        }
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
        applyAiRatingIfNeeded(request, received);
        Notification saved = notificationRepository.save(received);

        PriorityClient.PriorityResult priorityResult = priorityClient.predict(saved);
        saved.setPriorityScore(priorityResult.score());
        saved.setPrioritizedAt(Instant.now());
        saved.setStatus(NotificationStatus.PRIORITIZED);
        Notification prioritized = notificationRepository.save(saved);
        firebaseSyncService.saveNotification(prioritized);

        log.info("Ingested notification id={} platform={} status={} score={} ratingSource={}",
                prioritized.getId(), prioritized.getPlatform(), prioritized.getStatus(),
                prioritized.getPriorityScore(), prioritized.getRatingSource());
        NotificationResponse response = NotificationResponse.from(prioritized, false, priorityResult.fallbackUsed());
        sseReceiverService.publishIngested(response);
        return response;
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
            Notification normalized = normalizer.normalize(req);
            normalized.setRatingSource("Rule Fallback");
            uniqueToPersist.add(normalized);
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
        for (Notification n : prioritizedList) {
            firebaseSyncService.saveNotification(n);
        }

        List<NotificationResponse> responses = prioritizedList.stream()
                .map(n -> NotificationResponse.from(n, false, batchResult.fallbackUsed()))
                .toList();
        for (NotificationResponse resp : responses) {
            sseReceiverService.publishIngested(resp);
        }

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

    private void applyAiRatingIfNeeded(NotificationRequest request, Notification notification) {
        if (request.getUrgency() != null && request.getDeadlineHours() != null) {
            notification.setRatingSource("Explicit");
            return;
        }
        Optional<AiRatingResult> ai = aiAnalyzerService.analyze(
                notification.getPlatform(),
                notification.getSender(),
                notification.getSenderType(),
                notification.getMessage()
        );
        if (ai.isPresent()) {
            AiRatingResult rating = ai.get();
            if (request.getUrgency() == null) {
                notification.setUrgency(rating.urgency());
            }
            if (request.getDeadlineHours() == null) {
                notification.setDeadlineHours(rating.deadlineHours());
            }
            notification.setRatingSource("AI:" + rating.provider());
            notification.setAiReason(rating.reason());
        } else {
            notification.setRatingSource("Rule Fallback");
        }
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

    @Transactional(readOnly = true)
    public List<RankedNotificationResponse> listRanked(
            String lens, String platform, String recipient, String ownerEmail) {
        List<Notification> recent = filterItems(
                notificationRepository.findTop100ByOrderByCreatedAtDesc(), platform, recipient);
        return availabilityService.rank(recent, lens, ownerEmail);
    }

    @Transactional(readOnly = true)
    public DaaInsightsReport getDaaInsights(
            String platform, int budgetMs, int topK, String recipient, String ownerEmail) {
        List<Notification> recent = filterItems(
                notificationRepository.findTop100ByOrderByCreatedAtDesc(), platform, recipient);
        return availabilityService.computeInsights(recent, budgetMs, topK, ownerEmail);
    }

    public void syncNotificationToFirebase(Long id) {
        if (id == null || !firebaseSyncService.isConfigured()) {
            return;
        }
        notificationRepository.findById(id).ifPresent(firebaseSyncService::saveNotification);
    }

    @Transactional
    public void clearAll() {
        notificationRepository.deleteAll();
        deduplicationService.clearCache();
        queueService.resetInMemoryQueue();
        firebaseSyncService.deleteAllNotifications();
    }

    @Transactional
    public int clearForRecipient(String recipient) {
        if (recipient == null || recipient.isBlank()) {
            clearAll();
            return 0;
        }
        String target = recipient.trim();
        List<Notification> matching = notificationRepository.findByRecipientUserIgnoreCase(target);
        if (matching.isEmpty()) {
            return 0;
        }
        notificationRepository.deleteAll(matching);
        for (Notification n : matching) {
            firebaseSyncService.deleteNotificationById(n.getId());
        }
        log.info("Cleared {} notifications for recipient={}", matching.size(), target);
        return matching.size();
    }

    private static List<Notification> filterItems(
            List<Notification> list, String platform, String recipient) {
        return list.stream()
                .filter(n -> {
                    if (platform != null && !platform.isBlank() && !"all".equalsIgnoreCase(platform.trim())) {
                        if (!n.getPlatform().equalsIgnoreCase(platform.trim())) {
                            return false;
                        }
                    }
                    if (recipient != null && !recipient.isBlank()) {
                        String target = recipient.trim().toLowerCase(Locale.ROOT);
                        String r = n.getRecipientUser() == null ? "" : n.getRecipientUser().trim().toLowerCase(Locale.ROOT);
                        return r.equals(target) || r.equals("default-user") || r.equals("student-demo") || r.isEmpty();
                    }
                    return true;
                })
                .toList();
    }
}
