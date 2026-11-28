package com.sgr.utilitytools_v1.app;

import com.sgr.utilitytools_v1.clock.timer.TimerService;
import com.sgr.utilitytools_v1.navigation.Navigator;
import com.sgr.utilitytools_v1.navigation.View;
import com.sgr.utilitytools_v1.util.AppConfig;
import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
import java.net.URI;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;

public class MainController implements Initializable {

    private static final System.Logger LOG = System.getLogger(MainController.class.getName());

    @FXML private VBox sidebarContainer;
    @FXML private Button btnSeta;
    @FXML private StackPane mainPane;

    private boolean menuOpen = true;

    private static final double EXPANDED_WIDTH = 220;
    private static final double COLLAPSED_WIDTH = 60;

    private final Map<Button, String> buttonTexts = new HashMap<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        Navigator.setMainPane(mainPane);
        Navigator.loadView(View.DASHBOARD);

        for (Node node : sidebarContainer.getChildren()) {
            if (node instanceof Button btn) {
                buttonTexts.put(btn, btn.getText());
            }
        }

        // Aviso global de fim do temporizador: funciona mesmo que o usuário esteja em outra tela.
        TimerService.getInstance().finishedProperty().addListener((obs, wasFinished, isFinished) -> {
            if (isFinished) {
                notifyTimerFinished();
            }
        });
    }

    private void notifyTimerFinished() {
        Platform.runLater(() -> {
            try {
                java.awt.Toolkit.getDefaultToolkit().beep();
            } catch (Exception e) {
                LOG.log(System.Logger.Level.WARNING, "Não foi possível emitir o som de alerta", e);
            }
        });
        Dialogs.info("Temporizador", "O tempo acabou!");
    }

    @FXML private void menu() {

        double targetWidth = menuOpen ? COLLAPSED_WIDTH : EXPANDED_WIDTH;

        Timeline timeline = new Timeline(
                new KeyFrame(Duration.millis(250),
                        new KeyValue(sidebarContainer.prefWidthProperty(), targetWidth)
                )
        );

        timeline.play();

        for (Node node : sidebarContainer.getChildren()) {
            if (node instanceof Button btn) {

                if (menuOpen) {
                    btn.setText(""); // recolhe
                    btn.setGraphicTextGap(0); // evita espaço estranho
                } else {
                    btn.setText(buttonTexts.get(btn)); // expande
                    btn.setGraphicTextGap(20);
                }
            }
        }

        menuOpen = !menuOpen;
    }

    @FXML private void openDashboard() { Navigator.loadView(View.DASHBOARD); }

    @FXML private void openSafe() { Navigator.loadView(View.PASSWORD_SAFE); }

    @FXML private void openDocuments() { Navigator.loadView(View.DOCUMENTS); }

    @FXML private void openPhoneContacts() { Navigator.loadView(View.PHONE_CONTACTS); }

    @FXML private void openClock() { Navigator.loadView(View.CLOCK); }

    @FXML private void openCalendar() { Navigator.loadView(View.CALENDAR); }

    @FXML private void openTimeSheet() { openExternal(AppConfig.TIMESHEET_URL, "Folha de Ponto"); }

    @FXML private void openIntranet() { openExternal(AppConfig.INTRANET_URL, "Intranet"); }

    /**
     * Abre uma URL configurada em config.properties no navegador padrão.
     * Roda fora da thread da interface para não travar a janela.
     */
    private void openExternal(String configKey, String label) {
        String url = AppConfig.get(configKey);
        if (url.isEmpty()) {
            Dialogs.warn(label, "A URL ainda não foi configurada. Defina '" + configKey
                    + "' em config.properties.");
            return;
        }
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Dialogs.error(label, "Este sistema não permite abrir o navegador automaticamente.");
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                Desktop.getDesktop().browse(new URI(url));
            } catch (Exception e) {
                LOG.log(System.Logger.Level.ERROR, "Falha ao abrir " + url, e);
                Dialogs.error(label, "Não foi possível abrir o endereço configurado.");
            }
        });
    }

    @FXML
    private void minimize() {
        ((Stage) mainPane.getScene().getWindow()).setIconified(true);
    }

    @FXML
    private void toggleMaximize() {
        Stage stage = (Stage) mainPane.getScene().getWindow();
        stage.setMaximized(!stage.isMaximized());
    }

    @FXML
    private void exit() {
        Platform.exit();
    }

}
