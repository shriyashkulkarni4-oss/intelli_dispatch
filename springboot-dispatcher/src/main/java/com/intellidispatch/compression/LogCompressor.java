package com.intellidispatch.compression;

/**
 * Pure-Java contract for Stage 13 log compression algorithms (Unit IV, Greedy).
 * Zero Spring, DB, or HTTP dependencies.
 */
public interface LogCompressor {

    record CompressedPayload(
            String algorithm,
            int originalBytes,
            int compressedDataBytes,
            int headerBytes,
            int totalCompressedBytes,
            long totalEncodedBits,
            double dataCompressionRatio,
            double totalCompressionRatio,
            byte[] packedBits,
            byte[] serializedWithHeader
    ) {
    }

    String name();

    CompressedPayload compress(String input);

    String decompress(CompressedPayload payload);
}
