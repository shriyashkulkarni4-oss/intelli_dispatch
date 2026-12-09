package com.intellidispatch.controller;

import com.intellidispatch.delivery.DeliveryService;
import com.intellidispatch.metrics.MetricsService;
import com.intellidispatch.model.BulkIngestionResponse;
import com.intellidispatch.model.BulkNotificationRequest;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.repository.ProcessingLogRepository;
import com.intellidispatch.scheduler.QueueService;
import com.intellidispatch.service.NotificationIngestionService;
import com.intellidispatch.service.PriorityClient;
import com.intellidispatch.service.SimulatorPayloadService;
import com.intellidispatch.service.UserAvailabilityService.DaaInsightsReport;
import com.intellidispatch.service.UserAvailabilityService.RankedNotificationResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for notification ingestion, lookup, health check, and platform simulation.
 */
@RestController
@RequestMapping("/api")
public class NotificationController {

    private final NotificationIngestionService ingestionService;
    private final SimulatorPayloadService simulatorService;
    private final PriorityClient priorityClient;
    private final QueueService queueService;
    private final DeliveryService deliveryService;
    private final MetricsService metricsService;
    private final ProcessingLogRepository logRepository;

    public NotificationController(
            NotificationIngestionService ingestionService,
            SimulatorPayloadService simulatorService,
            PriorityClient priorityClient,
            QueueService queueService,
            DeliveryService deliveryService,
            MetricsService metricsService,
            ProcessingLogRepository logRepository) {
        this.ingestionService = ingestionService;
        this.simulatorService = simulatorService;
        this.priorityClient = priorityClient;
        this.queueService = queueService;
        this.deliveryService = deliveryService;
        this.metricsService = metricsService;
        this.logRepository = logRepository;
    }

    @PostMapping({"/notifications", "/notifications/external"})
    public ResponseEntity<NotificationResponse> submitNotification(
            @Valid @RequestBody NotificationRequest request,
            @RequestParam(name = "autoProcess", defaultValue = "false") boolean autoProcess) {
        NotificationResponse response = ingestionService.ingestSingle(request);
        if (autoProcess && !response.duplicate()) {
            queueService.enqueueAllPrioritized();
            DeliveryService.DispatchBatchResult dispatched = deliveryService.dispatchAllQueued();
            for (NotificationResponse item : dispatched.processedItems()) {
                ingestionService.syncNotificationToFirebase(item.id());
                if (item.id().equals(response.id())) {
                    response = item;
                }
            }
        }
        HttpStatus status = response.duplicate() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/notifications/bulk")
    public ResponseEntity<BulkIngestionResponse> submitBulk(
            @Valid @RequestBody BulkNotificationRequest request) {
        BulkIngestionResponse response = ingestionService.ingestBulk(request.getNotifications());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/notifications/{id}")
    public ResponseEntity<NotificationResponse> getNotification(@PathVariable Long id) {
        return ingestionService.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationResponse>> listRecentNotifications() {
        return ResponseEntity.ok(ingestionService.listRecent());
    }

    @GetMapping("/notifications/ranked")
    public ResponseEntity<List<RankedNotificationResponse>> listRankedNotifications(
            @RequestParam(name = "lens", defaultValue = "smart") String lens,
            @RequestParam(name = "platform", defaultValue = "all") String platform,
            @RequestParam(name = "recipient", required = false) String recipient,
            @RequestParam(name = "owner", required = false) String owner) {
        return ResponseEntity.ok(ingestionService.listRanked(lens, platform, recipient, owner));
    }

    @GetMapping("/notifications/daa-insights")
    public ResponseEntity<DaaInsightsReport> getDaaInsights(
            @RequestParam(name = "platform", defaultValue = "all") String platform,
            @RequestParam(name = "budgetMs", defaultValue = "150") int budgetMs,
            @RequestParam(name = "k", defaultValue = "3") int k,
            @RequestParam(name = "recipient", required = false) String recipient,
            @RequestParam(name = "owner", required = false) String owner) {
        return ResponseEntity.ok(ingestionService.getDaaInsights(platform, budgetMs, k, recipient, owner));
    }

    @DeleteMapping("/notifications")
    public ResponseEntity<Map<String, Object>> clearNotifications(
            @RequestParam(name = "recipient", required = false) String recipient) {
        if (recipient != null && !recipient.isBlank()) {
            int deleted = ingestionService.clearForRecipient(recipient);
            return ResponseEntity.ok(Map.of("status", "cleared", "deleted", deleted, "recipient", recipient));
        }
        ingestionService.clearAll();
        logRepository.deleteAll();
        metricsService.resetMetrics();
        return ResponseEntity.ok(Map.of("status", "cleared"));
    }

    @PostMapping("/simulate/{platform}")
    public ResponseEntity<BulkIngestionResponse> simulatePlatform(
            @PathVariable String platform,
            @RequestParam(name = "count", defaultValue = "3") int count) {
        List<NotificationRequest> payloads = simulatorService.generatePayloads(platform, count);
        BulkIngestionResponse response = ingestionService.ingestBulk(payloads);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        boolean mlHealthy = priorityClient.isHealthy();
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "priorityServiceHealthy", mlHealthy
        ));
    }
}
