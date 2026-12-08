package com.intellidispatch.compression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HuffmanLogCompressorTest {

    private final HuffmanLogCompressor huffman = new HuffmanLogCompressor();
    private final FixedWidthLogCompressor fixedWidth = new FixedWidthLogCompressor();

    @Test
    void losslessRoundtripOnEmptySingleSymbolAndRealisticLogs() {
        for (String sample : new String[]{
                "",
                "A",
                "AAAAAAAAAA",
                buildRealisticLogs(200)
        }) {
            var compressed = huffman.compress(sample);
            assertEquals(sample, huffman.decompress(compressed));
        }
    }

    @Test
    void huffmanOutperformsFixedWidthAndRawUtf8OnRealisticProcessingLogs() {
        String logs = buildRealisticLogs(300);
        var huff = huffman.compress(logs);
        var base = fixedWidth.compress(logs);

        assertEquals(logs, huffman.decompress(huff));
        assertTrue(huff.dataCompressionRatio() > 1.3,
                "Expected >1.3x data compression ratio on repetitive logs, got " + huff.dataCompressionRatio());
        assertTrue(huff.totalCompressionRatio() > 1.2,
                "Expected >1.2x self-contained compression ratio on 300 logs, got " + huff.totalCompressionRatio());
        assertTrue(huff.totalEncodedBits() < base.totalEncodedBits(),
                "Huffman bits (" + huff.totalEncodedBits() + ") should beat fixed-width bits (" + base.totalEncodedBits() + ")");
    }

    private static String buildRealisticLogs(int lines) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= lines; i++) {
            sb.append("2026-12-08T15:30:00Z id=").append(i)
                    .append(" platform=telegram status=SENT attempts=1 queueWaitMs=4 processingMs=6\n");
        }
        return sb.toString();
    }
}
