package com.intellidispatch.controller;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.intellidispatch.delivery.DeliveryService;
import com.intellidispatch.metrics.MetricsService;
import com.intellidispatch.repository.NotificationRepository;
import com.intellidispatch.repository.ProcessingLogRepository;
import com.intellidispatch.scheduler.QueueService;
import com.intellidispatch.service.DeduplicationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class MetricsAndLogsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ProcessingLogRepository logRepository;

    @Autowired
    private DeduplicationService deduplicationService;

    @Autowired
    private QueueService queueService;

    @Autowired
    private DeliveryService deliveryService;

    @Autowired
    private MetricsService metricsService;

    @BeforeEach
    void resetAll() {
        deliveryService.resetAttemptSimulator();
        deliveryService.updateConfiguration(4, 100, 2, 1L, 0.0, false);
        queueService.resetInMemoryQueue();
        logRepository.deleteAll();
        notificationRepository.deleteAll();
        deduplicationService.clearCache();
        metricsService.resetMetrics();
    }

    @AfterEach
    void tearDown() {
        deliveryService.resetAttemptSimulator();
    }

    @Test
    void recordsDeliveryMetricsStoresLogsAndCompressesWithHuffman() throws Exception {
        mockMvc.perform(post("/api/simulate/all?count=3"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accepted", is(18)));

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"platform\":\"manual\",\"sender\":\"FailNode\",\"message\":\"Will fail\"}"))
                .andExpect(status().isCreated());

        deliveryService.setAttemptSimulator((n, attempt) -> {
            if ("FailNode".equals(n.getSender())) {
                throw new IllegalStateException("Timeout");
            }
        });

        mockMvc.perform(post("/api/delivery/dispatch?autoEnqueue=true&all=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dispatched", is(19)))
                .andExpect(jsonPath("$.sent", is(18)))
                .andExpect(jsonPath("$.failed", is(1)));

        mockMvc.perform(get("/api/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProcessed", is(19)))
                .andExpect(jsonPath("$.sentCount", is(18)))
                .andExpect(jsonPath("$.failedCount", is(1)))
                .andExpect(jsonPath("$.maxQueueSize", is(19)))
                .andExpect(jsonPath("$.storedLogCount", is(19)))
                .andExpect(jsonPath("$.throughputPerSec", greaterThan(0.0)))
                .andExpect(jsonPath("$.avgQueueWaitMs", greaterThanOrEqualTo(0.0)))
                .andExpect(jsonPath("$.avgProcessingTimeMs", greaterThanOrEqualTo(0.0)));

        mockMvc.perform(get("/api/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(19)));

        MvcResult compressRes = mockMvc.perform(post("/api/logs/compress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logEntriesCompressed", is(19)))
                .andExpect(jsonPath("$.roundtripVerified", is(true)))
                .andExpect(jsonPath("$.dataCompressionRatio", greaterThan(1.2)))
                .andExpect(jsonPath("$.totalCompressionRatio", greaterThan(1.0)))
                .andReturn();

        String body = compressRes.getResponse().getContentAsString();
        assertTrue(body.contains("\"huffmanEncodedBits\""));
        assertTrue(body.contains("\"fixedWidthBaselineBits\""));
    }
}
