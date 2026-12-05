package com.sgr.utilitytools_v1.clock.timer;

import com.sgr.utilitytools_v1.clock.ClockService;
import com.sgr.utilitytools_v1.clock.TimeFormat;
import com.sgr.utilitytools_v1.util.ScrollStepper;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;

public class TimerController {
    @FXML private Arc bgArc;
    @FXML private Label timeLabel;
    @FXML private VBox selectTimerPane;
    @FXML private VBox paneArc;
    @FXML private Label lblHoras;
    @FXML private Label lblMinutos;
    @FXML private Label lblSegundos;
    @FXML private GridPane selectorGrid;

    private final TimerService service = TimerService.getInstance();
    private ChangeListener<Number> tickListener;

    // Um acumulador por coluna (horas, minutos, segundos) para a roda do mouse.
    private final ScrollStepper[] scrollSteppers = {
            new ScrollStepper(40), new ScrollStepper(40), new ScrollStepper(40)
    };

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
        double progress = service.getPreciseProgress();
        bgArc.setLength(360 * progress);
        bgArc.setVisible(progress > 0); // arco de comprimento 0 com ponta arredondada vira um pontinho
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

    // Horas vão de 0 a 10; minutos e segundos de 0 a 59. Passar do limite dá a volta.
    private static final int HORAS_VALORES = 11;

    private void changeHoras(int delta) {
        int horas = Math.floorMod(service.getHoras() + delta, HORAS_VALORES);
        service.setH(horas);
        lblHoras.setText(String.format("%02d", horas));
    }

    private void changeMinutos(int delta) {
        int minutos = Math.floorMod(service.getMinutos() + delta, 60);
        service.setM(minutos);
        lblMinutos.setText(String.format("%02d", minutos));
    }

    private void changeSegundos(int delta) {
        int segundos = Math.floorMod(service.getSegundos() + delta, 60);
        service.setS(segundos);
        lblSegundos.setText(String.format("%02d", segundos));
    }

    @FXML private void btnHmais() { changeHoras(1); }
    @FXML private void btnHmenos() { changeHoras(-1); }
    @FXML private void btnMmais() { changeMinutos(1); }
    @FXML private void btnMmenos() { changeMinutos(-1); }
    @FXML private void btnSmais() { changeSegundos(1); }
    @FXML private void btnSmenos() { changeSegundos(-1); }

    /**
     * Roda do mouse sobre o seletor: rolar para cima soma, para baixo subtrai.
     * A coluna (horas, minutos ou segundos) é definida pela posição do mouse.
     */
    @FXML
    private void onScrollSelector(ScrollEvent event) {
        double width = selectorGrid.getWidth();
        if (width <= 0) return;

        int column = (int) (event.getX() / width * 3);
        column = Math.max(0, Math.min(2, column));

        int steps = scrollSteppers[column].steps(event.getDeltaY());
        if (steps != 0) {
            switch (column) {
                case 0 -> changeHoras(steps);
                case 1 -> changeMinutos(steps);
                default -> changeSegundos(steps);
            }
        }
        event.consume();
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
