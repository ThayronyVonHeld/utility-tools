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
import com.sgr.utilitytools_v1.util.Theme;
import com.sgr.utilitytools_v1.util.WindowControls;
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
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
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
    @FXML private Button btnMaximize;
    @FXML private Button navDashboard;
    @FXML private Button navCalendar;
    @FXML private Button navDocuments;
    @FXML private Button navSafe;
    @FXML private Button navContacts;
    @FXML private Button navClock;
    @FXML private StackPane mainPane;

    private static final int SNOOZE_MINUTES = 5;

    private final AlarmSound sound = new AlarmSound();

    private boolean menuOpen = true;

    // Precisam bater com o prefWidth da sidebar no main.fxml (224) e caber o ícone: 68 = 2*10 de padding + 2*12 do botão + ícone.
    private static final double EXPANDED_WIDTH = 224;
    private static final double COLLAPSED_WIDTH = 68;

    private final Map<Button, String> buttonTexts = new HashMap<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {

        Navigator.setMainPane(mainPane);

        // Uma tela mais alta que a janela não pode "empurrar" o layout (a sidebar ficava cortada embaixo):
        // o painel de conteúdo aceita ser menor que o conteúdo e recorta o excesso (telas longas rolam por conta própria).
        mainPane.setMinSize(0, 0);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(mainPane.widthProperty());
        clip.heightProperty().bind(mainPane.heightProperty());
        mainPane.setClip(clip);

        // A sidebar destaca a tela aberta, mesmo quando ela é aberta por outro lugar (ex.: atalhos do Dashboard).
        Map<View, Button> navByView = Map.of(
                View.DASHBOARD, navDashboard,
                View.CALENDAR, navCalendar,
                View.DOCUMENTS, navDocuments,
                View.PASSWORD_SAFE, navSafe,
                View.PHONE_CONTACTS, navContacts,
                View.CLOCK, navClock);
        Navigator.setOnViewChanged(view -> {
            for (Button b : navByView.values()) {
                b.getStyleClass().remove("nav-item-active");
            }
            Button active = navByView.get(view);
            if (active != null) {
                active.getStyleClass().add("nav-item-active");
            }
        });

        Navigator.loadView(View.DASHBOARD);

        // Os lembretes do calendário precisam disparar desde a abertura do app,
        // mesmo que a tela do Calendário nunca seja aberta. Idempotente: só existe um agendador.
        CalendarService.getInstance().startReminderScheduler();


        for (Node node : sidebarContainer.getChildren()) {
            if (node instanceof Button btn) {
                buttonTexts.put(btn, btn.getText());
                // Caixa de largura fixa: ícones de larguras diferentes não desalinham mais o texto dos itens.
                if (btn.getGraphic() != null) {
                    StackPane iconBox = new StackPane(btn.getGraphic());
                    iconBox.setMinWidth(22);
                    iconBox.setPrefWidth(22);
                    iconBox.setMaxWidth(22);
                    btn.setGraphic(iconBox);
                }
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
            Theme.apply(alert);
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

        boolean collapsing = menuOpen;
        for (Node node : sidebarContainer.getChildren()) {
            if (node instanceof Button btn) {

                if (collapsing) {
                    btn.setText(""); // recolhe
                    btn.setGraphicTextGap(0); // evita espaço estranho
                    btn.setTooltip(new Tooltip(buttonTexts.get(btn))); // sem o texto, o ícone precisa de dica
                } else {
                    btn.setText(buttonTexts.get(btn)); // expande
                    btn.setGraphicTextGap(12);
                    btn.setTooltip(null);
                }
            } else if (node instanceof Label || node instanceof Separator) {
                // Os títulos de seção não cabem em 68 px: somem enquanto o menu está recolhido.
                boolean hide = collapsing && node instanceof Label;
                node.setVisible(!hide);
                node.setManaged(!hide);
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
        // Maximização própria: a da plataforma cobre a barra de tarefas em janelas sem decoração.
        WindowControls.toggleMaximize(stage);
        WindowControls.refreshMaximizeButton(stage, btnMaximize);
    }

    @FXML
    private void exit() {
        Platform.exit();
    }

}
