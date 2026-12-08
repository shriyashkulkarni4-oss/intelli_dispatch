package com.intellidispatch.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.intellidispatch.delivery.DeliveryService;
import com.intellidispatch.model.Notification;
import com.intellidispatch.model.NotificationStatus;
import com.intellidispatch.repository.NotificationRepository;
import com.intellidispatch.scheduler.QueueService;
import com.intellidispatch.service.DeduplicationService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class DeliveryAndReceiverIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private DeduplicationService deduplicationService;

    @Autowired
    private QueueService queueService;

    @Autowired
    private DeliveryService deliveryService;

    @BeforeEach
    void setUp() {
        deliveryService.resetAttemptSimulator();
        deliveryService.updateConfiguration(4, 100, 3, 0L, 0.0, false);
        queueService.resetInMemoryQueue();
        repository.deleteAll();
        deduplicationService.clearCache();
    }

    @AfterEach
    void tearDown() {
        deliveryService.resetAttemptSimulator();
    }

    @Test
    void dispatchesSimulatedNotificationsInBatchesAndServesSseDashboard() throws Exception {
        mockMvc.perform(post("/api/simulate/all?count=1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accepted", is(6)));

        // Reconfigure batchSize = 2 and workerCount = 2
        mockMvc.perform(post("/api/delivery/config")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workerCount\":2,\"batchSize\":2,\"maxRetries\":3,\"simulatedLatencyMs\":0,\"failureRate\":0.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workerCount", is(2)))
                .andExpect(jsonPath("$.batchSize", is(2)));

        // First batch processes 2 out of 6
        mockMvc.perform(post("/api/delivery/dispatch?autoEnqueue=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dispatched", is(2)))
                .andExpect(jsonPath("$.sent", is(2)))
                .andExpect(jsonPath("$.failed", is(0)));

        assertEquals(4L, repository.countByStatus(NotificationStatus.QUEUED));
        assertEquals(2L, repository.countByStatus(NotificationStatus.SENT));

        // Dispatch remaining 4
        mockMvc.perform(post("/api/delivery/dispatch?all=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dispatched", is(4)))
                .andExpect(jsonPath("$.sent", is(4)));

        assertEquals(6L, repository.countByStatus(NotificationStatus.SENT));

        // Verify SSE endpoint and static dashboard page
        mockMvc.perform(get("/api/stream"))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted());

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("IntelliDispatch")))
                .andExpect(content().string(containsString("id=\"root\"")));
    }

    @Test
    void retriesTransientFailuresAndIsolatesPermanentFailures() throws Exception {
        String bulk = """
                {
                  "notifications": [
                    {"platform": "manual", "sender": "FailForever", "message": "Permanent failure item", "urgency": 5},
                    {"platform": "manual", "sender": "FlakyOnce", "message": "Transient error item", "urgency": 4},
                    {"platform": "manual", "sender": "HealthyItem", "message": "Normal delivery item", "urgency": 3}
                  ]
                }
                """;
        mockMvc.perform(post("/api/notifications/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulk))
                .andExpect(status().isCreated());

        deliveryService.updateConfiguration(2, 100, 3, 0L, 0.0, false);
        deliveryService.setAttemptSimulator((notification, attempt) -> {
            if ("FailForever".equals(notification.getSender())) {
                throw new IllegalStateException("Downstream 503");
            }
            if ("FlakyOnce".equals(notification.getSender()) && attempt == 1) {
                throw new IllegalStateException("Temporary timeout");
            }
        });

        mockMvc.perform(post("/api/delivery/dispatch?autoEnqueue=true&all=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dispatched", is(3)))
                .andExpect(jsonPath("$.sent", is(2)))
                .andExpect(jsonPath("$.failed", is(1)));

        List<Notification> all = repository.findAll();
        Notification permanentFail = all.stream().filter(n -> "FailForever".equals(n.getSender())).findFirst().orElseThrow();
        Notification flakyOk = all.stream().filter(n -> "FlakyOnce".equals(n.getSender())).findFirst().orElseThrow();
        Notification healthy = all.stream().filter(n -> "HealthyItem".equals(n.getSender())).findFirst().orElseThrow();

        assertEquals(NotificationStatus.FAILED, permanentFail.getStatus());
        assertEquals(3, permanentFail.getAttempts());
        assertEquals("Downstream 503", permanentFail.getFailureReason());
        assertNotNull(permanentFail.getProcessedAt());

        assertEquals(NotificationStatus.SENT, flakyOk.getStatus());
        assertEquals(2, flakyOk.getAttempts());

        assertEquals(NotificationStatus.SENT, healthy.getStatus());
        assertEquals(1, healthy.getAttempts());
    }
}
