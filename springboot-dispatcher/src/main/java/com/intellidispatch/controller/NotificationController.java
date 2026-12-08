package com.intellidispatch.controller;

import com.intellidispatch.model.BulkIngestionResponse;
import com.intellidispatch.model.BulkNotificationRequest;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.service.NotificationIngestionService;
import com.intellidispatch.service.PriorityClient;
import com.intellidispatch.service.SimulatorPayloadService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    public NotificationController(
            NotificationIngestionService ingestionService,
            SimulatorPayloadService simulatorService,
            PriorityClient priorityClient) {
        this.ingestionService = ingestionService;
        this.simulatorService = simulatorService;
        this.priorityClient = priorityClient;
    }

    @PostMapping({"/notifications", "/notifications/external"})
    public ResponseEntity<NotificationResponse> submitNotification(
            @Valid @RequestBody NotificationRequest request) {
        NotificationResponse response = ingestionService.ingestSingle(request);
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
