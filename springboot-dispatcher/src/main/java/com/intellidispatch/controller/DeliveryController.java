package com.intellidispatch.delivery;

import com.intellidispatch.controller.*;
import com.intellidispatch.scheduler.QueueService;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * REST and Server-Sent Events (SSE) endpoints for Stage 11 delivery and Stage 12 live receiver.
 */
@RestController
@RequestMapping("/api")
public class DeliveryController {

    public record DeliveryConfigRequest(
            Integer workerCount,
            Integer batchSize,
            Integer maxRetries,
            Long simulatedLatencyMs,
            Double failureRate,
            Boolean telegramOutboundEnabled
    ) {
    }

    private final DeliveryService deliveryService;
    private final DeliveryProperties deliveryProperties;
    private final QueueService queueService;
    private final SseReceiverService sseReceiverService;
    private final TelegramOutboundClient telegramOutboundClient;

    public DeliveryController(
            DeliveryService deliveryService,
            DeliveryProperties deliveryProperties,
            QueueService queueService,
            SseReceiverService sseReceiverService,
            TelegramOutboundClient telegramOutboundClient) {
        this.deliveryService = deliveryService;
        this.deliveryProperties = deliveryProperties;
        this.queueService = queueService;
        this.sseReceiverService = sseReceiverService;
        this.telegramOutboundClient = telegramOutboundClient;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamProcessedNotifications() {
        return sseReceiverService.subscribe();
    }

    @PostMapping("/delivery/dispatch")
    public ResponseEntity<DeliveryService.DispatchBatchResult> dispatch(
            @RequestParam(name = "autoEnqueue", defaultValue = "false") boolean autoEnqueue,
            @RequestParam(name = "all", defaultValue = "false") boolean all,
            @RequestParam(name = "batchSize", required = false) Integer batchSize) {
        if (autoEnqueue) {
            queueService.enqueueAllPrioritized();
        }
        DeliveryService.DispatchBatchResult result = all
                ? deliveryService.dispatchAllQueued()
                : (batchSize != null
                        ? deliveryService.dispatchBatch(batchSize)
                        : deliveryService.dispatchNextBatch());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/delivery/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        return ResponseEntity.ok(Map.of(
                "workerCount", deliveryProperties.getWorkerCount(),
                "batchSize", deliveryProperties.getBatchSize(),
                "maxRetries", deliveryProperties.getMaxRetries(),
                "simulatedLatencyMs", deliveryProperties.getSimulatedLatencyMs(),
                "failureRate", deliveryProperties.getFailureRate(),
                "telegramOutboundEnabled", deliveryProperties.isTelegramOutboundEnabled(),
                "telegramOutboundReady", telegramOutboundClient.isConfiguredAndEnabled(),
                "sseSubscribers", sseReceiverService.subscriberCount()
        ));
    }

    @PostMapping("/delivery/config")
    public ResponseEntity<Map<String, Object>> updateConfig(@RequestBody DeliveryConfigRequest req) {
        deliveryService.updateConfiguration(
                req.workerCount(),
                req.batchSize(),
                req.maxRetries(),
                req.simulatedLatencyMs(),
                req.failureRate(),
                req.telegramOutboundEnabled()
        );
        return getConfig();
    }
}
