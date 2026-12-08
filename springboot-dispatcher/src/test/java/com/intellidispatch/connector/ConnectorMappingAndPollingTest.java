package com.intellidispatch.connector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellidispatch.model.BulkIngestionResponse;
import com.intellidispatch.model.NotificationRequest;
import com.intellidispatch.model.NotificationResponse;
import com.intellidispatch.model.NotificationStatus;
import com.intellidispatch.service.NotificationIngestionService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ConnectorMappingAndPollingTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void telegramPollsGetUpdatesAndMapsPayload() {
        ConnectorProperties props = new ConnectorProperties();
        props.getTelegram().setBotToken("dummy-token");
        props.getTelegram().setMode("live");

        NotificationIngestionService ingestion = mock(NotificationIngestionService.class);
        when(ingestion.ingestBulk(anyList())).thenAnswer(inv -> {
            List<NotificationRequest> reqs = inv.getArgument(0);
            return new BulkIngestionResponse(reqs.size(), reqs.size(), 0, true, List.of(dummyResponse("telegram")));
        });

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.telegram.org/botdummy-token/getUpdates?offset=0&timeout=0"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "ok": true,
                          "result": [
                            {
                              "update_id": 500,
                              "message": {
                                "message_id": 10,
                                "date": 1700000000,
                                "chat": {"id": 99},
                                "from": {"username": "prof_sharma", "is_bot": false},
                                "text": "Urgent: lab report due in 2 hours"
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        TelegramConnector connector = new TelegramConnector(props, ingestion, builder, "https://api.telegram.org");
        List<NotificationResponse> out = connector.pollOnce();

        assertEquals(1, out.size());
        server.verify();
    }

    @Test
    void gmailRefreshesTokenAndPollsHistoryId() {
        ConnectorProperties props = new ConnectorProperties();
        props.getGmail().setClientId("cid");
        props.getGmail().setClientSecret("csec");
        props.getGmail().setRefreshToken("rtok");

        NotificationIngestionService ingestion = mock(NotificationIngestionService.class);
        when(ingestion.ingestBulk(anyList())).thenReturn(
                new BulkIngestionResponse(1, 1, 0, true, List.of(dummyResponse("gmail"))));

        RestClient.Builder gmailBuilder = RestClient.builder();
        RestClient.Builder oauthBuilder = RestClient.builder();
        MockRestServiceServer gmailServer = MockRestServiceServer.bindTo(gmailBuilder).build();
        MockRestServiceServer oauthServer = MockRestServiceServer.bindTo(oauthBuilder).build();

        oauthServer.expect(requestTo("https://oauth2.googleapis.com/token"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"acc-123\"}", MediaType.APPLICATION_JSON));

        gmailServer.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/me/history?startHistoryId=100&historyTypes=messageAdded"))
                .andExpect(header("Authorization", "Bearer acc-123"))
                .andRespond(withSuccess("""
                        {
                          "historyId": "105",
                          "history": [
                            {"messagesAdded": [{"message": {"id": "m-42"}}]}
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        gmailServer.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/me/messages/m-42?format=metadata&metadataHeaders=From&metadataHeaders=Subject"))
                .andRespond(withSuccess("""
                        {
                          "id": "m-42",
                          "internalDate": "1700000000000",
                          "snippet": "Please submit before 5 PM today",
                          "payload": {
                            "headers": [
                              {"name": "From", "value": "Prof. Rao <rao@univ.edu>"},
                              {"name": "Subject", "value": "Assignment 3"}
                            ]
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        GmailConnector connector = new GmailConnector(
                props, ingestion, gmailBuilder, oauthBuilder,
                "https://gmail.googleapis.com", "https://oauth2.googleapis.com/token");
        connector.setLastHistoryId("100");

        List<NotificationResponse> res = connector.pollOnce();
        assertEquals(1, res.size());
        assertTrue(GmailConnector.buildInstalledAppAuthUrl("cid", "http://localhost:8080/callback")
                .contains("gmail.readonly"));
        oauthServer.verify();
        gmailServer.verify();
    }

    @Test
    void xConnectorRespects429RateLimitBackoff() {
        ConnectorProperties props = new ConnectorProperties();
        props.getX().setEnabled(true);
        props.getX().setMode("live");
        props.getX().setBearerToken("x-token");
        props.getX().setUserId("999");

        NotificationIngestionService ingestion = mock(NotificationIngestionService.class);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        HttpHeaders headers = new HttpHeaders();
        headers.add("x-rate-limit-reset", String.valueOf((System.currentTimeMillis() / 1000L) + 120));
        server.expect(requestTo("https://api.twitter.com/2/users/999/mentions?tweet.fields=created_at,author_id"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).headers(headers));

        XConnector connector = new XConnector(props, ingestion, builder, "https://api.twitter.com");
        List<NotificationResponse> out = connector.pollOnce();

        assertTrue(out.isEmpty());
        assertTrue(connector.getBackoffUntilEpochMs() > System.currentTimeMillis());
        server.verify();
    }

    @Test
    void mapsGitHubWhatsAppAndInstagramPayloads() throws Exception {
        ConnectorProperties props = new ConnectorProperties();

        GitHubConnector gh = new GitHubConnector(props);
        assertNull(gh.mapWebhookPayload("ping", "d-1", objectMapper.readTree("{\"zen\":\"keep\"}")));
        NotificationRequest ghReq = gh.mapWebhookPayload("pull_request", "deliv-9", objectMapper.readTree("""
                {
                  "action": "opened",
                  "repository": {"full_name": "kaust/IntelliDispatch"},
                  "sender": {"login": "octocat", "type": "User"},
                  "pull_request": {"id": 77, "number": 12, "title": "Add CustomBinaryHeap"}
                }
                """));
        assertNotNull(ghReq);
        assertEquals("github", ghReq.getPlatform());
        assertEquals("gh-deliv-9", ghReq.getExternalId());
        assertEquals("Development", ghReq.getCategory());

        WhatsAppConnector wa = new WhatsAppConnector(props);
        List<NotificationRequest> waItems = wa.mapWebhookPayload(objectMapper.readTree("""
                {
                  "entry": [{
                    "changes": [{
                      "value": {
                        "metadata": {"display_phone_number": "15550001111"},
                        "contacts": [{"wa_id": "919999999999", "profile": {"name": "Aarav"}}],
                        "messages": [{"id": "wamid.1", "from": "919999999999", "timestamp": "1700000000", "type": "text", "text": {"body": "Urgent demo check"}}]
                      }
                    }]
                  }]
                }
                """));
        assertEquals(1, waItems.size());
        assertEquals("Aarav", waItems.get(0).getSender());
        assertEquals("wa-wamid.1", waItems.get(0).getExternalId());

        InstagramConnector ig = new InstagramConnector(props);
        List<NotificationRequest> igItems = ig.mapWebhookPayload(objectMapper.readTree("""
                {
                  "entry": [{
                    "time": 1700000000,
                    "messaging": [
                      {"sender": {"id": "u-1"}, "recipient": {"id": "biz-1"}, "timestamp": 1700000000000, "message": {"mid": "m-1", "text": "Hello business"}},
                      {"sender": {"id": "biz-1"}, "recipient": {"id": "u-1"}, "timestamp": 1700000001000, "message": {"mid": "m-echo", "text": "Echo", "is_echo": true}}
                    ],
                    "changes": [
                      {"field": "comments", "value": {"id": "c-1", "text": "Nice release!", "from": {"username": "dev_fan"}}}
                    ]
                  }]
                }
                """));
        assertEquals(2, igItems.size());
        assertEquals("ig-msg-m-1", igItems.get(0).getExternalId());
        assertEquals("ig-comments-c-1", igItems.get(1).getExternalId());
    }

    private static NotificationResponse dummyResponse(String platform) {
        return new NotificationResponse(
                1L, platform, "ext-1", "sender", "msg", "Chat", "User", "General",
                3, 3, 24.0, 50.0, NotificationStatus.PRIORITIZED, 0, null, 15,
                platform, "user", Instant.now(), Instant.now(), null, false, true);
    }
}
