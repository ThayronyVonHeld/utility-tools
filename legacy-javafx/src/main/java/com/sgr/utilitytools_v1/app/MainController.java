package com.sgr.utilitytools_v1.app;

import com.sgr.utilitytools_v1.calendar.CalendarService;
import com.sgr.utilitytools_v1.clock.alarm.Alarm;
import com.sgr.utilitytools_v1.clock.alarm.AlarmService;
import com.sgr.utilitytools_v1.clock.timer.TimerService;
import com.sgr.utilitytools_v1.navigation.Navigator;
import com.sgr.utilitytools_v1.navigation.View;
import com.sgr.utilitytools_v1.util.AlarmSound;
import com.sgr.utilitytools_v1.util.AppConfig;
import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

<<<<<<< HEAD
import java.awt.*;
=======
import java.awt.Desktop;
>>>>>>> teste
import java.net.URI;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;

public class MainController implements Initializable {

    private static final System.Logger LOG = System.getLogger(MainController.class.getName());

    @FXML private VBox sidebarContainer;
    @FXML private Button btnSeta;
    @FXML private Button btnIntranet;
    @FXML private Button btnTimeSheet;
    @FXML private StackPane mainPane;

    private static final int SNOOZE_MINUTES = 5;

    private final AlarmSound sound = new AlarmSound();

    private boolean menuOpen = true;

    private static final double EXPANDED_WIDTH = 220;
    private static final double COLLAPSED_WIDTH = 60;

    private final Map<Button, String> buttonTexts = new HashMap<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        Navigator.setMainPane(mainPane);
        Navigator.loadView(View.DASHBOARD);

        // Os lembretes do calendário precisam disparar desde a abertura do app,
        // mesmo que a tela do Calendário nunca seja aberta. Idempotente: só existe um agendador.
        CalendarService.getInstance().startReminderScheduler();


        for (Node node : sidebarContainer.getChildren()) {
            if (node instanceof Button btn) {
                buttonTexts.put(btn, btn.getText());
            }
        }

        // Avisos globais: funcionam mesmo que o usuário esteja em outra tela.
        TimerService.getInstance().finishedProperty().addListener((obs, wasFinished, isFinished) -> {
            if (isFinished) {
                showRinging("Temporizador", "O tempo acabou!", null);
            }
        });

        AlarmService.getInstance().addAlarmListener(alarm -> showRinging(
                alarm.displayName(),
                String.format("Alarme das %02d:%02d", alarm.getTime().getHour(), alarm.getTime().getMinute()),
                alarm));
    }

    /**
     * Toca o som e mostra o aviso até o usuário dispensar.
     * Se {@code snoozeable} não for nulo, oferece o botão de soneca.
     */
    private void showRinging(String title, String message, Alarm snoozeable) {
        Platform.runLater(() -> {
            sound.acquire();

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(title);
            alert.setContentText(message);

            // CANCEL_CLOSE permite fechar pelo "X" da janela.
            ButtonType dismiss = new ButtonType("Dispensar", ButtonBar.ButtonData.CANCEL_CLOSE);
            ButtonType snooze = new ButtonType("Soneca (" + SNOOZE_MINUTES + " min)", ButtonBar.ButtonData.LEFT);
            if (snoozeable != null) {
                alert.getButtonTypes().setAll(snooze, dismiss);
            } else {
                alert.getButtonTypes().setAll(dismiss);
            }

            alert.setOnHidden(e -> sound.release());
            alert.resultProperty().addListener((obs, oldResult, result) -> {
                if (snoozeable != null && result == snooze) {
                    AlarmService.getInstance().snooze(snoozeable, SNOOZE_MINUTES);
                }
            });
            alert.show();

            try {
                ((Stage) alert.getDialogPane().getScene().getWindow()).setAlwaysOnTop(true);
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Não foi possível manter o aviso em primeiro plano", e);
            }
        });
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
<<<<<<< HEAD
    private void openClock() {
        try {
            Navigator.loadView("/com/sgr/utilitytools_v1/clock/clock.fxml");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void openCalendar() {
        try {
            Navigator.loadView("/com/sgr/utilitytools_v1/calendar/calendar.fxml");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void openTimeSheet(){

        try {
            Desktop.getDesktop().browse(new URI("https://github.com/ThayronyVonHeld"));
        } catch (Exception e) {
            e.printStackTrace();
        }


}

    @FXML
    private void openIntranet(){

        try {

            Desktop.getDesktop().browse(new URI("https://github.com/ThayronyVonHeld"));
        } catch (Exception e) {
            e.printStackTrace();
        }

    }


    @FXML
=======
>>>>>>> teste
    private void exit() {
        Platform.exit();
    }

}
