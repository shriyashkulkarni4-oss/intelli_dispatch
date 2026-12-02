package com.intellidispatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.intellidispatch.model.Notification;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PriorityClientTest {

    private MockRestServiceServer mockServer;
    private PriorityClient priorityClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        priorityClient = new PriorityClient(builder, "http://localhost:5001", true);
    }

    @Test
    void predictsSingleAndBatchFromPythonService() {
        mockServer.expect(requestTo("http://localhost:5001/health"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"status\":\"ok\"}", MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("http://localhost:5001/predict"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"priority_score\":88.5}", MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("http://localhost:5001/predict/batch"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"predictions\":[{\"priority_score\":91.0},{\"priority_score\":42.5}]}",
                        MediaType.APPLICATION_JSON));

        assertTrue(priorityClient.isHealthy());

        Notification n1 = sampleNotification(5, 4, 1.0);
        PriorityClient.PriorityResult single = priorityClient.predict(n1);
        assertFalse(single.fallbackUsed());
        assertEquals(88.5, single.score(), 0.001);

        Notification n2 = sampleNotification(2, 2, 24.0);
        PriorityClient.BatchPriorityResult batch = priorityClient.predictBatch(List.of(n1, n2));
        assertFalse(batch.fallbackUsed());
        assertEquals(List.of(91.0, 42.5), batch.scores());

        mockServer.verify();
    }

    @Test
    void fallsBackDeterministicallyWhenPythonServiceFails() {
        mockServer.expect(requestTo("http://localhost:5001/predict"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        Notification n = sampleNotification(5, 5, 1.0);
        PriorityClient.PriorityResult result = priorityClient.predict(n);

        assertTrue(result.fallbackUsed());
        assertEquals(100.0, result.score(), 0.001);
        mockServer.verify();
    }

    private static Notification sampleNotification(int urgency, int baseImportance, double deadlineHours) {
        Notification n = new Notification();
        n.setSourceType("Chat");
        n.setSenderType("Professor");
        n.setCategory("Academic");
        n.setUrgency(urgency);
        n.setBaseImportance(baseImportance);
        n.setDeadlineHours(deadlineHours);
        return n;
    }
}
