package com.gharbaar.application.domain;

import java.time.LocalDateTime;

/**
 * =====================================================================
 * [LAYER: APPLICATION - DOMAIN]  Notification
 * A message saved by InAppNotifier (the Notifier of the DCD), e.g.
 * "Listing verified". Table: notifications.
 * =====================================================================
 */
public class Notification {

    private final int notificationID;
    private final String message;
    private final boolean read;
    private final LocalDateTime createdAt;

    public Notification(int notificationID, String message, boolean read, LocalDateTime createdAt) {
        this.notificationID = notificationID;
        this.message = message;
        this.read = read;
        this.createdAt = createdAt;
    }

    public int getNotificationID() { return notificationID; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
