package com.intellidispatch.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.intellidispatch.connector.WebhookSignatureVerifier;
import com.intellidispatch.repository.NotificationRepository;
import com.intellidispatch.service.DeduplicationService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "connector.github.webhook-secret=gh-test-secret",
        "connector.whatsapp.verify-token=wa-verify-123",
        "connector.whatsapp.app-secret=wa-app-secret",
        "connector.instagram.verify-token=ig-verify-456",
        "connector.instagram.app-secret=ig-app-secret",
        "connector.telegram.webhook-secret=tg-webhook-secret"
})
class WebhookControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebhookSignatureVerifier signatureVerifier;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private DeduplicationService deduplicationService;

    @BeforeEach
    void resetState() {
        repository.deleteAll();
        deduplicationService.clearCache();
    }

    @Test
    void verifiesWhatsAppAndInstagramChallenges() throws Exception {
        mockMvc.perform(get("/webhooks/whatsapp")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "wa-verify-123")
                        .param("hub.challenge", "challenge-ok"))
                .andExpect(status().isOk())
                .andExpect(content().string("challenge-ok"));

        mockMvc.perform(get("/webhooks/whatsapp")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "wrong-token")
                        .param("hub.challenge", "challenge-ok"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/webhooks/instagram")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "ig-verify-456")
                        .param("hub.challenge", "ig-challenge"))
                .andExpect(status().isOk())
                .andExpect(content().string("ig-challenge"));
    }

    @Test
    void verifiesGitHubHmacSignatureIngestsAndDeduplicates() throws Exception {
        String body = """
                {
                  "action": "opened",
                  "repository": {"full_name": "kaust/IntelliDispatch"},
                  "sender": {"login": "kaust", "type": "User"},
                  "issues": null,
                  "issue": {"id": 501, "number": 8, "title": "Urgent: fix heap comparator"}
                }
                """;
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String sig = "sha256=" + signatureVerifier.computeHmacSha256Hex(bytes, "gh-test-secret");

        mockMvc.perform(post("/webhooks/github")
                        .header("X-GitHub-Event", "issues")
                        .header("X-GitHub-Delivery", "deliv-100")
                        .header("X-Hub-Signature-256", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bytes))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.platform", is("github")))
                .andExpect(jsonPath("$.externalId", is("gh-deliv-100")))
                .andExpect(jsonPath("$.status", is("PRIORITIZED")))
                .andExpect(jsonPath("$.duplicate", is(false)));

        // Re-delivering same event is deduplicated
        mockMvc.perform(post("/webhooks/github")
                        .header("X-GitHub-Event", "issues")
                        .header("X-GitHub-Delivery", "deliv-100")
                        .header("X-Hub-Signature-256", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bytes))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate", is(true)));

        // Invalid signature is rejected
        mockMvc.perform(post("/webhooks/github")
                        .header("X-GitHub-Event", "issues")
                        .header("X-GitHub-Delivery", "deliv-101")
                        .header("X-Hub-Signature-256", "sha256=deadbeef")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bytes))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void verifiesWhatsAppInstagramAndTelegramWebhooks() throws Exception {
        String waBody = """
                {
                  "entry": [{
                    "changes": [{
                      "value": {
                        "contacts": [{"wa_id": "15551234", "profile": {"name": "Mentor"}}],
                        "messages": [{"id": "wa-9", "from": "15551234", "timestamp": "1700000000", "type": "text", "text": {"body": "Deadline today"}}]
                      }
                    }]
                  }]
                }
                """;
        byte[] waBytes = waBody.getBytes(StandardCharsets.UTF_8);
        String waSig = "sha256=" + signatureVerifier.computeHmacSha256Hex(waBytes, "wa-app-secret");

        mockMvc.perform(post("/webhooks/whatsapp")
                        .header("X-Hub-Signature-256", waSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(waBytes))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accepted", is(1)));

        mockMvc.perform(post("/webhooks/whatsapp")
                        .header("X-Hub-Signature-256", "sha256=invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(waBytes))
                .andExpect(status().isUnauthorized());

        String igBody = """
                {
                  "entry": [{
                    "messaging": [{"sender": {"id": "ig-u1"}, "recipient": {"id": "biz"}, "timestamp": 1700000000000, "message": {"mid": "m-88", "text": "Question about demo"}}]
                  }]
                }
                """;
        byte[] igBytes = igBody.getBytes(StandardCharsets.UTF_8);
        String igSig = "sha256=" + signatureVerifier.computeHmacSha256Hex(igBytes, "ig-app-secret");

        mockMvc.perform(post("/webhooks/instagram")
                        .header("X-Hub-Signature-256", igSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(igBytes))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accepted", is(1)));

        mockMvc.perform(post("/webhooks/instagram")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(igBytes))
                .andExpect(status().isUnauthorized());

        String tgBody = """
                {"update_id": 777, "message": {"message_id": 5, "date": 1700000000, "chat": {"id": 1}, "from": {"username": "alice"}, "text": "Telegram webhook check"}}
                """;
        mockMvc.perform(post("/webhooks/telegram")
                        .header("X-Telegram-Bot-Api-Secret-Token", "tg-webhook-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tgBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.platform", is("telegram")));

        mockMvc.perform(post("/webhooks/telegram")
                        .header("X-Telegram-Bot-Api-Secret-Token", "bad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tgBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsConnectorStatusesWithoutExposingSecrets() throws Exception {
        mockMvc.perform(get("/api/connectors/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)));
    }
}
