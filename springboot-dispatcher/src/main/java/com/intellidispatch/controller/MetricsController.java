package com.intellidispatch.controller;

import com.intellidispatch.metrics.MetricsService;
import com.intellidispatch.model.ProcessingLogEntry;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for Stage 13 performance metrics and Huffman-compressed processing logs.
 */
@RestController
@RequestMapping("/api")
public class MetricsController {

    private final MetricsService metricsService;

    public MetricsController(MetricsService metricsService) {
        this.metricsService = metricsService;
    }

    @GetMapping("/metrics")
    public ResponseEntity<MetricsService.MetricsSnapshot> getMetrics() {
        return ResponseEntity.ok(metricsService.getSnapshot());
    }

    @GetMapping("/logs")
    public ResponseEntity<List<ProcessingLogEntry>> getRecentLogs() {
        return ResponseEntity.ok(metricsService.recentLogs());
    }

    @PostMapping("/logs/compress")
    public ResponseEntity<MetricsService.LogCompressionReport> compressLogs() {
        return ResponseEntity.ok(metricsService.compressStoredLogs());
    }
}
