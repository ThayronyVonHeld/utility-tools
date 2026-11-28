package com.sgr.utilitytools_v1.navigation;

import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public final class Navigator {

    private static final System.Logger LOG = System.getLogger(Navigator.class.getName());

    private static StackPane mainPane;

    private Navigator() {}

    public static void setMainPane(StackPane pane) {
        mainPane = pane;
    }

    public static void loadView(View view) {
        loadView(view.path());
    }

    public static void loadView(String fxml) {
        try {
            URL url = Navigator.class.getResource(fxml);
            if (url == null) {
                throw new IOException("FXML não encontrado: " + fxml);
            }
            Parent root = FXMLLoader.load(url);
            mainPane.getChildren().setAll(root);
        } catch (Exception e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao carregar a tela " + fxml, e);
            Dialogs.error("Erro ao abrir a tela", "Não foi possível carregar a tela solicitada.");
        }
    }
}
