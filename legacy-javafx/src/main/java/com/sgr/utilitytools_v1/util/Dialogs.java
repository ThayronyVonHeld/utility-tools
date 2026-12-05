package com.sgr.utilitytools_v1.util;

import com.sgr.utilitytools_v1.util.Theme;

import javafx.application.Platform;
import javafx.scene.control.Alert;

/**
 * Diálogos simples para dar feedback ao usuário.
 * Sempre executa na thread do JavaFX (via runLater), então é seguro chamar de qualquer lugar,
 * inclusive de dentro de listeners disparados durante animações.
 */
public final class Dialogs {

    private Dialogs() {}

    public static void error(String title, String message) {
        show(Alert.AlertType.ERROR, title, message);
    }

    public static void warn(String title, String message) {
        show(Alert.AlertType.WARNING, title, message);
    }

    public static void info(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type);
            Theme.apply(alert);
            alert.setTitle(title);
            alert.setHeaderText(title);
            alert.setContentText(message);
            alert.show();
        });
    }
}
