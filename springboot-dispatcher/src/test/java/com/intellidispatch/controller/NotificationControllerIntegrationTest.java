package com.intellidispatch.controller;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.intellidispatch.repository.NotificationRepository;
import com.intellidispatch.service.DeduplicationService;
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
class NotificationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private DeduplicationService deduplicationService;

    @BeforeEach
    void cleanDb() {
        repository.deleteAll();
        deduplicationService.clearCache();
    }

    @Test
    void ingestsSingleNotificationPersistsAndDeduplicates() throws Exception {
        String body = """
                {
                  "platform": "telegram",
                  "externalId": "tg-1001",
                  "sender": "Prof. Kulkarni",
                  "message": "Urgent: submit lab report within 2 hours",
                  "urgency": 5,
                  "baseImportance": 4,
                  "deadlineHours": 2.0
                }
                """;

        MvcResult created = mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.platform", is("telegram")))
                .andExpect(jsonPath("$.status", is("PRIORITIZED")))
                .andExpect(jsonPath("$.duplicate", is(false)))
                .andExpect(jsonPath("$.priorityScore", greaterThan(50.0)))
                .andReturn();

        String json = created.getResponse().getContentAsString();
        String id = json.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(get("/api/notifications/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalId", is("tg-1001")))
                .andExpect(jsonPath("$.status", is("PRIORITIZED")));

        // Duplicate submission with same (platform, externalId) is dropped
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate", is(true)));
    }

    @Test
    void ingestsBulkWithDuplicateFiltering() throws Exception {
        String bulkBody = """
                {
                  "notifications": [
                    {
                      "platform": "github",
                      "externalId": "gh-1",
                      "sender": "ci-bot",
                      "message": "Critical build failure on main"
                    },
                    {
                      "platform": "github",
                      "externalId": "gh-1",
                      "sender": "ci-bot",
                      "message": "Critical build failure on main"
                    },
                    {
                      "platform": "gmail",
                      "externalId": "mail-2",
                      "sender": "dean@university.edu",
                      "message": "Exam schedule posted"
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/notifications/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bulkBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.submitted", is(3)))
                .andExpect(jsonPath("$.accepted", is(2)))
                .andExpect(jsonPath("$.duplicatesDropped", is(1)))
                .andExpect(jsonPath("$.notifications", hasSize(2)));
    }

    @Test
    void rejectsInvalidPayloadAndReturns404ForMissingId() throws Exception {
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"platform\":\"telegram\",\"sender\":\"\",\"message\":\"\",\"urgency\":9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation failed")))
                .andExpect(jsonPath("$.fields.sender").exists())
                .andExpect(jsonPath("$.fields.message").exists())
                .andExpect(jsonPath("$.fields.urgency").exists());

        mockMvc.perform(get("/api/notifications/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void simulatesAllPlatformsAndRejectsUnknownPlatform() throws Exception {
        mockMvc.perform(post("/api/simulate/all?count=1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.submitted", is(6)))
                .andExpect(jsonPath("$.accepted", is(6)))
                .andExpect(jsonPath("$.duplicatesDropped", is(0)));

        mockMvc.perform(post("/api/simulate/unknown-platform"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void allowsMultipleManualNotificationsWithoutExternalId() throws Exception {
        String manualBody = """
                {
                  "platform": "manual",
                  "sender": "Operator",
                  "message": "Manual check 1"
                }
                """;
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manualBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicate", is(false)));

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manualBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicate", is(false)));
    }
}
