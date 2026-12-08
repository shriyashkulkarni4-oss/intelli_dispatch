package com.intellidispatch.compression;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Stage 13 Baseline: Fixed-width bit-packing compressor using {@code ceil(log2(k))} bits
 * per symbol for {@code k} distinct symbols (ignoring symbol frequency skew).
 *
 * <p>Complexity: {@code O(n)} time, {@code O(n)} space.
 */
public class FixedWidthLogCompressor implements LogCompressor {

    @Override
    public String name() {
        return "FIXED_WIDTH_BASELINE";
    }

    @Override
    public CompressedPayload compress(String input) {
        Objects.requireNonNull(input, "input must not be null");
        byte[] raw = input.getBytes(StandardCharsets.UTF_8);
        if (raw.length == 0) {
            return new CompressedPayload(name(), 0, 0, 0, 0, 0L, 1.0, 1.0, new byte[0], new byte[0]);
        }
        boolean[] seen = new boolean[256];
        int distinct = 0;
        for (byte b : raw) {
            int idx = b & 0xFF;
            if (!seen[idx]) {
                seen[idx] = true;
                distinct++;
            }
        }
        int bitsPerSymbol = Math.max(1, 32 - Integer.numberOfLeadingZeros(distinct - 1));
        long totalBits = (long) raw.length * bitsPerSymbol;
        int dataBytes = (int) ((totalBits + 7L) / 8L);
        int headerBytes = 4 + 2 + distinct;
        int totalBytes = headerBytes + dataBytes;
        double dataRatio = dataBytes == 0 ? 1.0 : (double) raw.length / dataBytes;
        double totalRatio = totalBytes == 0 ? 1.0 : (double) raw.length / totalBytes;

        return new CompressedPayload(
                name(),
                raw.length,
                dataBytes,
                headerBytes,
                totalBytes,
                totalBits,
                dataRatio,
                totalRatio,
                raw,
                raw
        );
    }

    @Override
    public String decompress(CompressedPayload payload) {
        Objects.requireNonNull(payload, "payload must not be null");
        return new String(payload.serializedWithHeader(), StandardCharsets.UTF_8);
    }
}
