package com.sgr.utilitytools_v1.clock.stopwatch;

import com.sgr.utilitytools_v1.clock.ClockService;
import com.sgr.utilitytools_v1.clock.TimeFormat;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;

public class StopwatchController {

    @FXML private Label lblTimer;
    @FXML private Button startPause;
    @FXML private Button lapReset;
    @FXML private ListView<String> listLap;
    @FXML private HBox painel;

    private final StopwatchService service = StopwatchService.getInstance();
    private ChangeListener<Number> tickListener;

    @FXML
    public void initialize() {

        listLap.setItems(service.getLaps()); // Vincula os itens da lista

        painel.visibleProperty().bind(Bindings.isEmpty(service.getLaps()).not());
        painel.managedProperty().bind(painel.visibleProperty()); // Vincula a visibilidade do painel

        updateButton(service.isRunning());
        lblTimer.setText(TimeFormat.hmsMillis(service.getElapsedTime())); // Sincroniza o estado visual inicial

        tickListener = (obs, oldVal, newVal) ->
                lblTimer.setText(TimeFormat.hmsMillis(service.getElapsedTime()));
        ClockService.getInstance().tickProperty().addListener(tickListener);

        // O Navigator recarrega o FXML a cada navegação. Ao sair da cena, removemos o
        // listener para não acumular controllers antigos escutando o relógio.
        lblTimer.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                ClockService.getInstance().tickProperty().removeListener(tickListener);
            }
        });
    }


    @FXML
    private void btnStartStop() {
        if (service.isRunning()) {
            service.pause();
        } else {
            service.start();
        }
        updateButton(service.isRunning());
    }

    @FXML
    public void btnLapReset() {
        if (service.isRunning()) {
            service.nextLap();
        } else {
            service.reset();
            lblTimer.setText(TimeFormat.hmsMillis(0));
        }
        // Atualiza o estado dos botões após a mudança
        updateButton(service.isRunning());
    }

    private void updateButton(boolean isRunning) {
        if (isRunning) {
            startPause.setText("Pausar");
            lapReset.setText("Volta");
            lapReset.setDisable(false);
        } else {
            startPause.setText("Iniciar");

            if (service.getElapsedTime() > 0) {
                lapReset.setText("Zerar");
                lapReset.setDisable(false);
            } else {
                lapReset.setText("Volta");
                lapReset.setDisable(true);
            }
        }
    }
}
