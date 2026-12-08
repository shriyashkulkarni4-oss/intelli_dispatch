package com.intellidispatch.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.intellidispatch.repository.NotificationRepository;
import com.intellidispatch.scheduler.QueueService;
import com.intellidispatch.service.DeduplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class QueueControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private DeduplicationService deduplicationService;

    @Autowired
    private QueueService queueService;

    @BeforeEach
    void reset() {
        queueService.resetInMemoryQueue();
        queueService.switchStrategy("CUSTOM_BINARY_HEAP");
        repository.deleteAll();
        deduplicationService.clearCache();
    }

    @Test
    void enqueuesPrioritizedNotificationsAndSwitchesStrategies() throws Exception {
        mockMvc.perform(post("/api/simulate/all?count=1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accepted", is(6)));

        mockMvc.perform(post("/api/queue/enqueue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enqueued", is(6)))
                .andExpect(jsonPath("$.queue.activeStrategy", is("CUSTOM_BINARY_HEAP")))
                .andExpect(jsonPath("$.queue.queuedCount", is(6)))
                .andExpect(jsonPath("$.queue.statusCounts.QUEUED", is(6)))
                .andExpect(jsonPath("$.queue.topItem.priorityScore").isNumber());

        mockMvc.perform(post("/api/queue/strategy/SORTED_LIST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeStrategy", is("SORTED_LIST")))
                .andExpect(jsonPath("$.queuedCount", is(6)));

        mockMvc.perform(get("/api/queue/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableStrategies", hasSize(4)))
                .andExpect(jsonPath("$.queuedCount", is(6)));

        mockMvc.perform(post("/api/queue/strategy/UNKNOWN"))
                .andExpect(status().isBadRequest());
    }
}
