package com.sgr.utilitytools_v1.notification;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;

public final class AppNotification {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final String id;
    private final NotificationSource source;
    private final String title;
    private final String message;
    private final LocalDateTime createdAt;
    private final String referenceId;
    private boolean read;

    public AppNotification(
            NotificationSource source,
            String title,
            String message,
            String referenceId
    ) {
        this.id = UUID.randomUUID().toString();
        this.source = Objects.requireNonNull(source, "source não pode ser nulo");
        this.title = Objects.requireNonNull(title, "title não pode ser nulo");
        this.message = message != null ? message : "";
        this.createdAt = LocalDateTime.now();
        this.referenceId = referenceId;
        this.read = false;
    }

    public String getId() {
        return id;
    }

    public NotificationSource getSource() {
        return source;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getFormattedTimestamp() {
        return createdAt.format(TIME_FMT);
    }

    public String getReferenceId() {
        return referenceId;
    }

    public boolean isRead() {
        return read;
    }

    public void markAsRead() {
        this.read = true;
    }
}