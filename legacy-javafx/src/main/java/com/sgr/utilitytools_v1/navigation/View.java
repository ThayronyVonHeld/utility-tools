package com.sgr.utilitytools_v1.navigation;

/** Telas navegáveis a partir do menu lateral. Centraliza os caminhos dos FXMLs. */
public enum View {
    DASHBOARD("/com/sgr/utilitytools_v1/dashboard/dashboard.fxml"),
    PASSWORD_SAFE("/com/sgr/utilitytools_v1/passwordsafe/passwordsafe.fxml"),
    DOCUMENTS("/com/sgr/utilitytools_v1/documents/documents.fxml"),
    PHONE_CONTACTS("/com/sgr/utilitytools_v1/phonescontacts/phonescontacts.fxml"),
    CLOCK("/com/sgr/utilitytools_v1/clock/clock.fxml"),
    CALENDAR("/com/sgr/utilitytools_v1/calendar/calendar.fxml");

    private final String path;

    View(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
