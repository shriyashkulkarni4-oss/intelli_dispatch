package com.intellidispatch.model;

/**
 * Lifecycle states of a notification across the 13-stage IntelliDispatch pipeline.
 */
public enum NotificationStatus {
    RECEIVED,
    PRIORITIZED,
    QUEUED,
    PROCESSING,
    SENT,
    FAILED
}
