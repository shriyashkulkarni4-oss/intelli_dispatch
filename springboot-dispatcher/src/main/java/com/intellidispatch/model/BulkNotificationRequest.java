package com.intellidispatch.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * Bulk ingestion request containing a non-empty list of notifications.
 */
public class BulkNotificationRequest {

    @NotEmpty(message = "notifications list must not be empty")
    @Valid
    private List<NotificationRequest> notifications;

    public List<NotificationRequest> getNotifications() {
        return notifications;
    }

    public void setNotifications(List<NotificationRequest> notifications) {
        this.notifications = notifications;
    }
}
