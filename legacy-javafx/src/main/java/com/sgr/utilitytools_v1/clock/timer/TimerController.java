package com.sgr.utilitytools_v1.clock.timer;

import com.sgr.utilitytools_v1.clock.ClockService;
import com.sgr.utilitytools_v1.clock.TimeFormat;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.shape.Arc;

public class TimerController {
    @FXML private Arc bgArc;
    @FXML private Label timeLabel;
    @FXML private AnchorPane selectTimerPane;
    @FXML private AnchorPane paneArc;
    @FXML private Label lblHoras;
    @FXML private Label lblMinutos;
    @FXML private Label lblSegundos;

    private final TimerService service = TimerService.getInstance();
    private ChangeListener<Number> tickListener;

    @FXML
    public void initialize() {
        tickListener = (obs, old, newVal) -> updateLabel();
        ClockService.getInstance().tickProperty().addListener(tickListener);

        // O Navigator recarrega o FXML a cada navegação. Quando esta tela sai da cena,
        // removemos o listener para não acumular controllers antigos escutando o relógio.
        timeLabel.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                ClockService.getInstance().tickProperty().removeListener(tickListener);
            }
        });

        updateLabel();
        selectTimerPane.setVisible(false);
    }

    private void updateLabel() {
        timeLabel.setText(TimeFormat.hms(service.getRemainingSeconds()));
        bgArc.setLength(360 * service.getPreciseProgress());
    }

    @FXML
    private void handlePlay() {
        if (service.getRemainingSeconds() <= 0) {
            // Nada configurado (ou já terminou): abre o seletor em vez de não fazer nada.
            OpenSelectTimer();
            return;
        }
        service.start();
    }

    @FXML private void handleStop() { service.pause(); }
    @FXML private void handleReset() { service.reset(); updateLabel(); }


    // Seletor de tempo

    @FXML
    private void OpenSelectTimer() {
        refreshSelectorLabels();
        selectTimerPane.setVisible(true);
        paneArc.setOpacity(0.25);
    }

    private void refreshSelectorLabels() {
        lblHoras.setText(String.format("%02d", service.getHoras()));
        lblMinutos.setText(String.format("%02d", service.getMinutos()));
        lblSegundos.setText(String.format("%02d", service.getSegundos()));
    }

    @FXML
    private void btnHmais() {
        int horas = service.getHoras();
        horas = horas < 10 ? horas + 1 : 0;
        service.setH(horas);
        lblHoras.setText(String.format("%02d", horas));
    }

    @FXML
    private void btnHmenos() {
        int horas = service.getHoras();
        horas = horas > 0 ? horas - 1 : 10;
        service.setH(horas);
        lblHoras.setText(String.format("%02d", horas));
    }

    @FXML
    private void btnMmais() {
        int minutos = service.getMinutos();
        minutos = minutos < 59 ? minutos + 1 : 0;
        service.setM(minutos);
        lblMinutos.setText(String.format("%02d", minutos));
    }

    @FXML
    private void btnMmenos() {
        int minutos = service.getMinutos();
        minutos = minutos > 0 ? minutos - 1 : 59;
        service.setM(minutos);
        lblMinutos.setText(String.format("%02d", minutos));
    }

    @FXML
    private void btnSmais() {
        int segundos = service.getSegundos();
        segundos = segundos < 59 ? segundos + 1 : 0;
        service.setS(segundos);
        lblSegundos.setText(String.format("%02d", segundos));
    }

    @FXML
    private void btnSmenos() {
        int segundos = service.getSegundos();
        segundos = segundos > 0 ? segundos - 1 : 59;
        service.setS(segundos);
        lblSegundos.setText(String.format("%02d", segundos));
    }

    @FXML
    private void playTimer() {
        int total = service.selectedTotalSeconds();
        if (total <= 0) {
            return; // tempo zerado: mantém o seletor aberto
        }
        service.setInitialTime(total);
        service.start();
        selectTimerPane.setVisible(false);
        paneArc.setOpacity(1);
    }
}
