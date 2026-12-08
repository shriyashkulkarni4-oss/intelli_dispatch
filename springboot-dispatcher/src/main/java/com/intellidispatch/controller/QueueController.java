package com.intellidispatch.controller;

import com.intellidispatch.scheduler.QueueService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Queue inspection and strategy management endpoints for Stage 5.
 */
@RestController
@RequestMapping("/api/queue")
public class QueueController {

    private final QueueService queueService;

    public QueueController(QueueService queueService) {
        this.queueService = queueService;
    }

    @GetMapping("/status")
    public ResponseEntity<QueueService.QueueStatusResponse> getQueueStatus() {
        return ResponseEntity.ok(queueService.getStatus());
    }

    @PostMapping("/enqueue")
    public ResponseEntity<Map<String, Object>> enqueuePrioritized() {
        int enqueued = queueService.enqueueAllPrioritized();
        return ResponseEntity.ok(Map.of(
                "enqueued", enqueued,
                "queue", queueService.getStatus()
        ));
    }

    @PostMapping("/strategy/{strategy}")
    public ResponseEntity<QueueService.QueueStatusResponse> switchStrategy(@PathVariable String strategy) {
        return ResponseEntity.ok(queueService.switchStrategy(strategy));
    }
}
