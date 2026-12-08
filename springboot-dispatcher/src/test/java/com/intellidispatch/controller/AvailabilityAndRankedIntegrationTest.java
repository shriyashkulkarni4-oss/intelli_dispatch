package com.intellidispatch.controller;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.intellidispatch.repository.NotificationRepository;
import com.intellidispatch.service.DeduplicationService;
import com.intellidispatch.service.UserAvailabilityService;
import com.intellidispatch.service.UserAvailabilityService.AvailabilityMode;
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
class AvailabilityAndRankedIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private DeduplicationService deduplicationService;

    @Autowired
    private UserAvailabilityService availabilityService;

    @BeforeEach
    void setup() {
        repository.deleteAll();
        deduplicationService.clearCache();
        availabilityService.updateState(AvailabilityMode.AVAILABLE, "Ready", 70, 88, null);
    }

    @AfterEach
    void resetAvailability() {
        availabilityService.updateState(AvailabilityMode.AVAILABLE, "Ready", 70, 88, null);
    }

    @Test
    void ranksUnifiedPlatformsAndRespectsFocusModeAvailability() throws Exception {
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "platform": "instagram",
                                  "sender": "random_friend",
                                  "message": "Check out this meme when you have time",
                                  "urgency": 1,
                                  "baseImportance": 1,
                                  "deadlineHours": 48.0
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/connectors/whatsapp/test-webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sender": "Prof. Rao",
                                  "message": "Urgent: DAA viva starts within 1 hour!",
                                  "phoneNumber": "919800001111"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accepted", is(1)));

        mockMvc.perform(post("/api/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "mode": "FOCUS_MODE",
                                  "statusNote": "In DAA Lab",
                                  "focusThreshold": 70
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode", is("FOCUS_MODE")));

        mockMvc.perform(get("/api/notifications/ranked?lens=smart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].platform", is("whatsapp")))
                .andExpect(jsonPath("$[0].breakdown.deferredByAvailability", is(false)))
                .andExpect(jsonPath("$[0].breakdown.effectiveScore", greaterThanOrEqualTo(70.0)))
                .andExpect(jsonPath("$[1].platform", is("instagram")))
                .andExpect(jsonPath("$[1].breakdown.deferredByAvailability", is(true)));
    }

    @Test
    void registersAndSearchesWorkspaceUserForSenderPortal() throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Parth",
                                  "email": "parth@intellidispatch.local"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Parth")))
                .andExpect(jsonPath("$.availabilityMode", is("AVAILABLE")));

        mockMvc.perform(get("/api/users/search?q=Parth"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email", is("parth@intellidispatch.local")));
    }

    @Test
    void computesLiveDaaInsightsAndKnapsackLensOnInbox() throws Exception {
        mockMvc.perform(post("/api/simulate/all?count=1"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/notifications/daa-insights?budgetMs=120&k=3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemCount", greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$.quickselectTopKIds", hasSize(3)))
                .andExpect(jsonPath("$.knapsackSelectedIds").isArray());

        mockMvc.perform(get("/api/notifications/ranked?lens=knapsack"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/notifications/ranked?lens=edf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void autoProcessesNotificationThroughQueueAndMetricsWhenRequested() throws Exception {
        mockMvc.perform(post("/api/notifications?autoProcess=true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "platform": "whatsapp",
                                  "sender": "Mom",
                                  "senderType": "Family",
                                  "message": "Call me immediately!"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("SENT")));

        mockMvc.perform(get("/api/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProcessed", greaterThanOrEqualTo(1)));
    }

    @Test
    void ranksGmailAboveInstagramAndHoldsLowItemsInBusyMode() throws Exception {
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "platform": "instagram",
                                  "sender": "Friend A",
                                  "message": "Check this reel when free"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "platform": "gmail",
                                  "sender": "Friend B",
                                  "message": "Check this note when free"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "mode": "BUSY",
                                  "busyThreshold": 58
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode", is("BUSY")));

        mockMvc.perform(get("/api/notifications/ranked?lens=smart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].platform", is("gmail")))
                .andExpect(jsonPath("$[0].breakdown.platformPoints", is(8.0)))
                .andExpect(jsonPath("$[1].platform", is("instagram")))
                .andExpect(jsonPath("$[1].breakdown.platformPoints", is(-5.0)))
                .andExpect(jsonPath("$[1].breakdown.deferredByAvailability", is(true)));
    }

    @Test
    void supportsCustomPlatformWeightsAndContactRoleAssignment() throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Rahul", "email": "rahul@example.com"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/contacts/role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerEmail": "parth@intellidispatch.local",
                                  "contactEmail": "rahul@example.com",
                                  "contactName": "Rahul",
                                  "role": "Professor"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is("Professor")));

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "platform": "instagram",
                                  "sender": "Rahul",
                                  "message": "Check this update",
                                  "recipientUser": "Parth"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "mode": "AVAILABLE",
                                  "platformWeights": {"instagram": 12.0}
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platformWeights.instagram", is(12.0)));

        mockMvc.perform(get("/api/notifications/ranked?lens=smart&recipient=Parth&owner=parth@intellidispatch.local"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].senderType", is("Professor")))
                .andExpect(jsonPath("$[0].breakdown.platformPoints", is(12.0)))
                .andExpect(jsonPath("$[0].breakdown.senderPoints", is(35.0)));

        mockMvc.perform(get("/api/system/integrations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiConfigured").isBoolean())
                .andExpect(jsonPath("$.firebaseConfigured").isBoolean());
    }
}
