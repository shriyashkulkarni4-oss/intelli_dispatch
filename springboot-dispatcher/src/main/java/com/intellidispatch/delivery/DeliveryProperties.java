package com.intellidispatch.delivery;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for Stage 11 worker-pool delivery and Stage 12 outbound receiver.
 */
@Component
@ConfigurationProperties(prefix = "intellidispatch.delivery")
public class DeliveryProperties {

    private int workerCount = 4;
    private int batchSize = 100;
    private int maxRetries = 3;
    private long simulatedLatencyMs = 5;
    private double failureRate = 0.0;
    private boolean autoDispatchEnabled = false;
    private boolean telegramOutboundEnabled = false;

    public int getWorkerCount() {
        return workerCount;
    }

    public void setWorkerCount(int workerCount) {
        this.workerCount = Math.max(1, workerCount);
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = Math.max(1, batchSize);
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = Math.max(1, maxRetries);
    }

    public long getSimulatedLatencyMs() {
        return simulatedLatencyMs;
    }

    public void setSimulatedLatencyMs(long simulatedLatencyMs) {
        this.simulatedLatencyMs = Math.max(0L, simulatedLatencyMs);
    }

    public double getFailureRate() {
        return failureRate;
    }

    public void setFailureRate(double failureRate) {
        this.failureRate = Math.max(0.0, Math.min(1.0, failureRate));
    }

    public boolean isAutoDispatchEnabled() {
        return autoDispatchEnabled;
    }

    public void setAutoDispatchEnabled(boolean autoDispatchEnabled) {
        this.autoDispatchEnabled = autoDispatchEnabled;
    }

    public boolean isTelegramOutboundEnabled() {
        return telegramOutboundEnabled;
    }

    public void setTelegramOutboundEnabled(boolean telegramOutboundEnabled) {
        this.telegramOutboundEnabled = telegramOutboundEnabled;
    }
}
