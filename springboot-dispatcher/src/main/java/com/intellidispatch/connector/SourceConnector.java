package com.intellidispatch.connector;

/**
 * Contract for every platform ingestion adapter (Stage 1 -> Stage 2).
 * Implementations support both {@code simulator} and {@code live} modes configured via
 * {@code connector.<platform>.mode}.
 */
public interface SourceConnector {

    /**
     * Lowercase platform identifier (e.g. "telegram", "github", "gmail", "whatsapp", "instagram", "x").
     */
    String platform();

    /**
     * Starts polling or marks the webhook adapter active.
     */
    void start();

    /**
     * Gracefully stops polling or marks the adapter inactive.
     */
    void stop();

    /**
     * Returns whether this connector is currently active.
     */
    default boolean isRunning() {
        return false;
    }
}
