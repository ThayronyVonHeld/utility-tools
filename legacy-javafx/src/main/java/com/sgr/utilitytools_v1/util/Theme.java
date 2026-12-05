package com.sgr.utilitytools_v1.util;

import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;

import java.net.URL;
import java.util.Objects;

/**
 * Aplica o tema global (theme.css) a qualquer janela do app.
 *
 * <p>A janela principal já recebe o tema no {@code MainApp}. Diálogos ({@code Alert}, {@code Dialog}) e janelas
 * próprias (como o editor de alarme) têm uma {@code Scene} separada e não herdam nada da janela principal,
 * então chamam {@link #apply(Dialog)} / {@link #apply(Scene)} para ficarem com a mesma cara do resto do app.
 */
public final class Theme {

    public static final String STYLESHEET = "/com/sgr/utilitytools_v1/app/theme.css";

    private Theme() {}

    public static String stylesheetUrl() {
        URL url = Theme.class.getResource(STYLESHEET);
        return Objects.requireNonNull(url, "theme.css não encontrado: " + STYLESHEET).toExternalForm();
    }

    public static void apply(Scene scene) {
        String css = stylesheetUrl();
        if (!scene.getStylesheets().contains(css)) {
            scene.getStylesheets().add(0, css); // primeiro: os CSS de cada tela continuam podendo sobrescrever
        }
    }

    public static void apply(DialogPane pane) {
        String css = stylesheetUrl();
        if (!pane.getStylesheets().contains(css)) {
            pane.getStylesheets().add(0, css);
        }
        if (!pane.getStyleClass().contains("app-dialog")) {
            pane.getStyleClass().add("app-dialog");
        }
    }

    public static void apply(Dialog<?> dialog) {
        apply(dialog.getDialogPane());
    }
}
