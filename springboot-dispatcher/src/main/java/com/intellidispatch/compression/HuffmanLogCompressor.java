package com.intellidispatch.compression;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Stage 13: Greedy Huffman Coding for Processing Log Compression (Unit IV, Greedy).
 *
 * <p>Paradigm: Greedy Prefix-Free Optimal Coding (Huffman Tree).
 *
 * <p>Algorithm &amp; Complexity Analysis:
 * <ol>
 *   <li>Count byte frequencies over input of length {@code n} bytes: {@code O(n)} time, {@code O(k)} space
 *       where {@code k <= 256} is distinct byte alphabet size.</li>
 *   <li>Insert {@code k} leaf nodes into a min-heap ordered by frequency and repeatedly merge the two
 *       minimum-frequency subtrees ({@code k - 1} merges): {@code O(k log k)} time.</li>
 *   <li>Traverse the Huffman tree to assign prefix-free bit codes: {@code O(k)} time.</li>
 *   <li>Encode {@code n} input bytes bit-by-bit and pack into bytes: {@code O(n)} output-proportional time.</li>
 *   <li>Decode by walking the tree from root per bit: {@code O(B)} where {@code B <= 8n} encoded bits.</li>
 * </ol>
 * Total complexity: {@code O(n + k log k)} = {@code O(n)} time (since {@code k <= 256}), {@code O(n)} space.
 */
public class HuffmanLogCompressor implements LogCompressor {

    private static final class Node {
        final int symbol; // 0..255 for leaf, -1 for internal
        final int freq;
        final Node left;
        final Node right;

        Node(int symbol, int freq, Node left, Node right) {
            this.symbol = symbol;
            this.freq = freq;
            this.left = left;
            this.right = right;
        }

        boolean isLeaf() {
            return left == null && right == null;
        }
    }

    @Override
    public String name() {
        return "HUFFMAN_GREEDY";
    }

    @Override
    public CompressedPayload compress(String input) {
        Objects.requireNonNull(input, "input must not be null");
        byte[] raw = input.getBytes(StandardCharsets.UTF_8);
        if (raw.length == 0) {
            return new CompressedPayload(name(), 0, 0, 0, 0, 0L, 1.0, 1.0, new byte[0], new byte[0]);
        }

        int[] freq = new int[256];
        int distinct = 0;
        for (byte b : raw) {
            int unsigned = b & 0xFF;
            if (freq[unsigned] == 0) {
                distinct++;
            }
            freq[unsigned]++;
        }

        Node root = buildTree(freq);
        String[] codes = new String[256];
        buildCodeTable(root, "", codes);

        // Pack encoded bits MSB-first into a byte array
        ByteArrayOutputStream bitOut = new ByteArrayOutputStream();
        int currentByte = 0;
        int bitCount = 0;
        long totalBits = 0L;

        for (byte b : raw) {
            String code = codes[b & 0xFF];
            for (int i = 0; i < code.length(); i++) {
                currentByte = (currentByte << 1) | (code.charAt(i) - '0');
                bitCount++;
                totalBits++;
                if (bitCount == 8) {
                    bitOut.write(currentByte);
                    currentByte = 0;
                    bitCount = 0;
                }
            }
        }
        if (bitCount > 0) {
            currentByte <<= (8 - bitCount);
            bitOut.write(currentByte);
        }
        byte[] packedBits = bitOut.toByteArray();

        byte[] headerAndData = serializeWithHeader(raw.length, distinct, freq, totalBits, packedBits);
        int headerBytes = headerAndData.length - packedBits.length;
        double dataRatio = packedBits.length == 0 ? 1.0 : (double) raw.length / packedBits.length;
        double totalRatio = headerAndData.length == 0 ? 1.0 : (double) raw.length / headerAndData.length;

        return new CompressedPayload(
                name(),
                raw.length,
                packedBits.length,
                headerBytes,
                headerAndData.length,
                totalBits,
                dataRatio,
                totalRatio,
                packedBits,
                headerAndData
        );
    }

    @Override
    public String decompress(CompressedPayload payload) {
        Objects.requireNonNull(payload, "payload must not be null");
        if (payload.originalBytes() == 0) {
            return "";
        }
        return decompressBytes(payload.serializedWithHeader());
    }

    public String decompressBytes(byte[] serialized) {
        Objects.requireNonNull(serialized, "serialized bytes must not be null");
        if (serialized.length == 0) {
            return "";
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(serialized))) {
            int originalLength = in.readInt();
            int distinct = in.readUnsignedShort();
            int[] freq = new int[256];
            for (int i = 0; i < distinct; i++) {
                int sym = in.readUnsignedByte();
                int count = in.readInt();
                freq[sym] = count;
            }
            long totalBits = in.readLong();
            int packedLen = in.readInt();
            byte[] packedBits = in.readNBytes(packedLen);

            Node root = buildTree(freq);
            byte[] decoded = new byte[originalLength];
            int outIdx = 0;
            Node curr = root;

            for (long bitPos = 0; bitPos < totalBits && outIdx < originalLength; bitPos++) {
                int byteIdx = (int) (bitPos >>> 3);
                int shift = 7 - (int) (bitPos & 7);
                int bit = (packedBits[byteIdx] >>> shift) & 1;

                if (root.isLeaf()) {
                    decoded[outIdx++] = (byte) root.symbol;
                    continue;
                }
                curr = (bit == 0) ? curr.left : curr.right;
                if (curr.isLeaf()) {
                    decoded[outIdx++] = (byte) curr.symbol;
                    curr = root;
                }
            }
            return new String(decoded, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to decompress Huffman payload", ex);
        }
    }

    private static Node buildTree(int[] freq) {
        PriorityQueue<Node> pq = new PriorityQueue<>(
                Comparator.<Node>comparingInt(n -> n.freq)
                        .thenComparingInt(n -> n.symbol));
        for (int sym = 0; sym < 256; sym++) {
            if (freq[sym] > 0) {
                pq.offer(new Node(sym, freq[sym], null, null));
            }
        }
        while (pq.size() > 1) {
            Node left = pq.poll();
            Node right = pq.poll();
            pq.offer(new Node(-1, left.freq + right.freq, left, right));
        }
        return pq.poll();
    }

    private static void buildCodeTable(Node node, String prefix, String[] codes) {
        if (node == null) {
            return;
        }
        if (node.isLeaf()) {
            codes[node.symbol] = prefix.isEmpty() ? "0" : prefix;
            return;
        }
        buildCodeTable(node.left, prefix + '0', codes);
        buildCodeTable(node.right, prefix + '1', codes);
    }

    private static byte[] serializeWithHeader(
            int originalLength, int distinct, int[] freq, long totalBits, byte[] packedBits) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(baos);
            out.writeInt(originalLength);
            out.writeShort(distinct);
            for (int sym = 0; sym < 256; sym++) {
                if (freq[sym] > 0) {
                    out.writeByte(sym);
                    out.writeInt(freq[sym]);
                }
            }
            out.writeLong(totalBits);
            out.writeInt(packedBits.length);
            out.write(packedBits);
            out.flush();
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to serialize Huffman payload", ex);
        }
    }
}
