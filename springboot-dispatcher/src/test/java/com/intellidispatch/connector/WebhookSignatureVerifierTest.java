package com.intellidispatch.connector;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class WebhookSignatureVerifierTest {

    private final WebhookSignatureVerifier verifier = new WebhookSignatureVerifier();

    @Test
    void verifiesValidHmacSha256SignatureAndRejectsTampering() {
        byte[] payload = "{\"action\":\"opened\"}".getBytes(StandardCharsets.UTF_8);
        String secret = "test-webhook-secret";
        String validHeader = "sha256=" + verifier.computeHmacSha256Hex(payload, secret);

        assertTrue(verifier.verifyHmacSha256(payload, validHeader, secret));
        assertFalse(verifier.verifyHmacSha256("{\"action\":\"closed\"}".getBytes(StandardCharsets.UTF_8), validHeader, secret));
        assertFalse(verifier.verifyHmacSha256(payload, validHeader, "wrong-secret"));
        assertFalse(verifier.verifyHmacSha256(payload, "sha1=1234", secret));
        assertFalse(verifier.verifyHmacSha256(payload, null, secret));
        assertFalse(verifier.verifyHmacSha256(payload, validHeader, ""));
    }

    @Test
    void verifiesPlainSecretToken() {
        assertTrue(verifier.verifyPlainSecret("my-verify-token", "my-verify-token"));
        assertFalse(verifier.verifyPlainSecret("wrong-token", "my-verify-token"));
        assertFalse(verifier.verifyPlainSecret(null, "my-verify-token"));
        assertFalse(verifier.verifyPlainSecret("any", ""));
    }
}
