package com.sgr.utilitytools_v1.notification;

public enum NotificationSource {
    CALENDAR_REMINDER("Lembrete"),
    ALARM("Alarme"),
    TIMER("Timer"),
    SYSTEM("Sistema");

    private final String label;

    NotificationSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}