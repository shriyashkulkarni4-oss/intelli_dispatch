package com.intellidispatch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Persisted Stage 13 processing log entry (never stores secrets or raw private message bodies).
 */
@Entity
@Table(name = "processing_logs")
public class ProcessingLogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "notification_id", nullable = false)
    private Long notificationId;

    @Column(nullable = false, length = 64)
    private String platform;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private NotificationStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "queue_wait_ms", nullable = false)
    private double queueWaitMs;

    @Column(name = "processing_time_ms", nullable = false)
    private double processingTimeMs;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt;

    public ProcessingLogEntry() {
    }

    public ProcessingLogEntry(
            Long notificationId,
            String platform,
            NotificationStatus status,
            int attempts,
            double queueWaitMs,
            double processingTimeMs,
            String failureReason,
            Instant loggedAt) {
        this.notificationId = notificationId;
        this.platform = platform;
        this.status = status;
        this.attempts = attempts;
        this.queueWaitMs = queueWaitMs;
        this.processingTimeMs = processingTimeMs;
        this.failureReason = failureReason;
        this.loggedAt = loggedAt;
    }

    public String toLogLine() {
        String errPart = (failureReason == null || failureReason.isBlank()) ? "" : " reason=" + failureReason;
        return String.format("%s notifId=%d platform=%s status=%s attempts=%d waitMs=%.2f procMs=%.2f%s",
                loggedAt, notificationId, platform, status, attempts, queueWaitMs, processingTimeMs, errPart);
    }

    public Long getId() {
        return id;
    }

    public Long getNotificationId() {
        return notificationId;
    }

    public String getPlatform() {
        return platform;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public double getQueueWaitMs() {
        return queueWaitMs;
    }

    public double getProcessingTimeMs() {
        return processingTimeMs;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getLoggedAt() {
        return loggedAt;
    }
}
