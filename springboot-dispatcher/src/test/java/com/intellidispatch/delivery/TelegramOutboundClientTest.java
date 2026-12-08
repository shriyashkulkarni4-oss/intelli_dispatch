package com.intellidispatch.delivery;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.intellidispatch.connector.ConnectorProperties;
import com.intellidispatch.model.Notification;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TelegramOutboundClientTest {

    @Test
    void sendsMessageWhenEnabledAndConfigured() {
        ConnectorProperties connProps = new ConnectorProperties();
        connProps.getTelegram().setBotToken("tg-secret-token");
        connProps.getTelegram().setDefaultChatId("12345678");

        DeliveryProperties delProps = new DeliveryProperties();
        delProps.setTelegramOutboundEnabled(true);

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.telegram.org/bottg-secret-token/sendMessage"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"ok\":true,\"result\":{\"message_id\":42}}", MediaType.APPLICATION_JSON));

        TelegramOutboundClient client = new TelegramOutboundClient(
                connProps, delProps, builder, "https://api.telegram.org");

        Notification n = new Notification();
        n.setId(7L);
        n.setPlatform("github");
        n.setSender("octocat");
        n.setMessage("PR #12 ready for review");
        n.setPriorityScore(82.5);

        assertTrue(client.sendNotification(n));
        server.verify();
    }

    @Test
    void skipsWhenDisabledOrMissingCredentials() {
        ConnectorProperties connProps = new ConnectorProperties();
        DeliveryProperties delProps = new DeliveryProperties();
        delProps.setTelegramOutboundEnabled(false);

        TelegramOutboundClient client = new TelegramOutboundClient(
                connProps, delProps, RestClient.builder(), "https://api.telegram.org");

        Notification n = new Notification();
        n.setId(1L);
        assertFalse(client.isConfiguredAndEnabled());
        assertFalse(client.sendNotification(n));
    }
}
