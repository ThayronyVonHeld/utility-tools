package com.sgr.utilitytools_v1.clock;

import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class ClockNavigator {

    private static final System.Logger LOG = System.getLogger(ClockNavigator.class.getName());

    public static void loadClockView(StackPane pane, String fxml) {
        try {
            URL url = ClockNavigator.class.getResource(fxml);
            if (url == null) {
                throw new IOException("FXML não encontrado: " + fxml);
            }
            Parent root = FXMLLoader.load(url);
            pane.getChildren().setAll(root);
        } catch (Exception e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao carregar a tela " + fxml, e);
            Dialogs.error("Erro ao abrir a tela", "Não foi possível carregar a tela solicitada.");
        }
    }
}
