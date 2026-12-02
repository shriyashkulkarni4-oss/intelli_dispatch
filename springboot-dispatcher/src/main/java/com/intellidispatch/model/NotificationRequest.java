package com.intellidispatch.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Inbound notification submission payload for single, bulk, and connector-mapped ingestion.
 */
public class NotificationRequest {

    @Size(max = 64, message = "platform must be at most 64 characters")
    private String platform;

    @Size(max = 128, message = "externalId must be at most 128 characters")
    private String externalId;

    @NotBlank(message = "sender is required")
    @Size(max = 255, message = "sender must be at most 255 characters")
    private String sender;

    @NotBlank(message = "message is required")
    @Size(max = 4000, message = "message must be at most 4000 characters")
    private String message;

    @Size(max = 64, message = "sourceType must be at most 64 characters")
    private String sourceType;

    @Size(max = 64, message = "senderType must be at most 64 characters")
    private String senderType;

    @Size(max = 64, message = "category must be at most 64 characters")
    private String category;

    @Min(value = 1, message = "urgency must be between 1 and 5")
    @Max(value = 5, message = "urgency must be between 1 and 5")
    private Integer urgency;

    @Min(value = 1, message = "baseImportance must be between 1 and 5")
    @Max(value = 5, message = "baseImportance must be between 1 and 5")
    private Integer baseImportance;

    @DecimalMin(value = "0.0", message = "deadlineHours must be >= 0")
    private Double deadlineHours;

    @Min(value = 1, message = "processingCostMs must be >= 1")
    private Integer processingCostMs;

    @Size(max = 64, message = "channel must be at most 64 characters")
    private String channel;

    @Size(max = 128, message = "recipientUser must be at most 128 characters")
    private String recipientUser;

    private Instant createdAt;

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

    public Integer getUrgency() {
        return urgency;
    }

    public void setUrgency(Integer urgency) {
        this.urgency = urgency;
    }

    public Integer getBaseImportance() {
        return baseImportance;
    }

    public void setBaseImportance(Integer baseImportance) {
        this.baseImportance = baseImportance;
    }

    public Double getDeadlineHours() {
        return deadlineHours;
    }

    public void setDeadlineHours(Double deadlineHours) {
        this.deadlineHours = deadlineHours;
    }

    public Integer getProcessingCostMs() {
        return processingCostMs;
    }

    public void setProcessingCostMs(Integer processingCostMs) {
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
}
