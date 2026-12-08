package com.intellidispatch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/**
 * Core persisted notification entity used across ingestion, prioritization, scheduling, and delivery.
 */
@Entity
@Table(
        name = "notifications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_platform_external_id",
                columnNames = {"platform", "external_id"}
        )
)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String platform;

    @Column(name = "external_id", length = 128)
    private String externalId;

    @Column(nullable = false, length = 255)
    private String sender;

    @Column(nullable = false, length = 4000)
    private String message;

    @Column(name = "source_type", nullable = false, length = 64)
    private String sourceType;

    @Column(name = "sender_type", nullable = false, length = 64)
    private String senderType;

    @Column(nullable = false, length = 64)
    private String category;

    @Column(nullable = false)
    private int urgency;

    @Column(name = "base_importance", nullable = false)
    private int baseImportance;

    @Column(name = "deadline_hours", nullable = false)
    private double deadlineHours;

    @Column(name = "priority_score", nullable = false)
    private double priorityScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private NotificationStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "processing_cost_ms", nullable = false)
    private int processingCostMs;

    @Column(nullable = false, length = 64)
    private String channel;

    @Column(name = "recipient_user", nullable = false, length = 128)
    private String recipientUser;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "prioritized_at")
    private Instant prioritizedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "rating_source", length = 64)
    private String ratingSource;

    @Column(name = "ai_reason", length = 255)
    private String aiReason;

    public Notification() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getSenderType() {
        return senderType;
    }

    public void setSenderType(String senderType) {
        this.senderType = senderType;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getUrgency() {
        return urgency;
    }

    public void setUrgency(int urgency) {
        this.urgency = urgency;
    }

    public int getBaseImportance() {
        return baseImportance;
    }

    public void setBaseImportance(int baseImportance) {
        this.baseImportance = baseImportance;
    }

    public double getDeadlineHours() {
        return deadlineHours;
    }

    public void setDeadlineHours(double deadlineHours) {
        this.deadlineHours = deadlineHours;
    }

    public double getPriorityScore() {
        return priorityScore;
    }

    public void setPriorityScore(double priorityScore) {
        this.priorityScore = priorityScore;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public void setStatus(NotificationStatus status) {
        this.status = status;
    }

    public int getAttempts() {
        return attempts;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public int getProcessingCostMs() {
        return processingCostMs;
    }

    public void setProcessingCostMs(int processingCostMs) {
        this.processingCostMs = processingCostMs;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getRecipientUser() {
        return recipientUser;
    }

    public void setRecipientUser(String recipientUser) {
        this.recipientUser = recipientUser;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getPrioritizedAt() {
        return prioritizedAt;
    }

    public void setPrioritizedAt(Instant prioritizedAt) {
        this.prioritizedAt = prioritizedAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }

    public String getRatingSource() {
        return ratingSource;
    }

    public void setRatingSource(String ratingSource) {
        this.ratingSource = ratingSource;
    }

    public String getAiReason() {
        return aiReason;
    }

    public void setAiReason(String aiReason) {
        this.aiReason = aiReason;
    }
}
