package com.intellidispatch.connector;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Verifies webhook signatures using constant-time comparison to prevent timing side-channels.
 * Supports {@code X-Hub-Signature-256: sha256=<hex>} (GitHub, WhatsApp, Instagram)
 * and {@code X-Telegram-Bot-Api-Secret-Token}.
 */
@Component
public class WebhookSignatureVerifier {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String SHA256_PREFIX = "sha256=";

    public boolean verifyHmacSha256(byte[] payload, String signatureHeader, String secret) {
        if (payload == null || signatureHeader == null || secret == null || secret.isBlank()) {
            return false;
        }
        String trimmedHeader = signatureHeader.trim();
        if (!trimmedHeader.toLowerCase(Locale.ROOT).startsWith(SHA256_PREFIX)) {
            return false;
        }
        String providedHex = trimmedHeader.substring(SHA256_PREFIX.length()).toLowerCase(Locale.ROOT);
        String expectedHex = computeHmacSha256Hex(payload, secret);
        return MessageDigest.isEqual(
                expectedHex.getBytes(StandardCharsets.UTF_8),
                providedHex.getBytes(StandardCharsets.UTF_8)
        );
    }

    public String computeHmacSha256Hex(byte[] payload, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] digest = mac.doFinal(payload);
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256 signature", ex);
        }
    }

    public boolean verifyPlainSecret(String headerValue, String expectedSecret) {
        if (headerValue == null || expectedSecret == null || expectedSecret.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedSecret.getBytes(StandardCharsets.UTF_8),
                headerValue.trim().getBytes(StandardCharsets.UTF_8)
        );
    }
}
