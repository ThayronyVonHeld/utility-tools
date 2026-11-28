package com.sgr.utilitytools_v1.clock.alarm;

import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Tela principal do Alarme: lista de alarmes, botão de novo alarme e edição ao clicar. */
public class AlarmViewController {

    private static final System.Logger LOG = System.getLogger(AlarmViewController.class.getName());
    private static final String ITEM_FXML = "/com/sgr/utilitytools_v1/clock/alarm/alarmitem.fxml";

    @FXML private ListView<Alarm> alarmList;

    private final AlarmService service = AlarmService.getInstance();
    private Runnable changeListener;
    private Timeline refreshTimer;

    @FXML
    public void initialize() {
        alarmList.setItems(service.getAlarms());
        alarmList.setPlaceholder(new Label("Nenhum alarme. Clique em \"Novo alarme\" para criar."));
        alarmList.setCellFactory(lv -> new AlarmCell());

        // Atualiza a lista quando um alarme se desliga sozinho após tocar...
        changeListener = alarmList::refresh;
        service.addChangeListener(changeListener);

        // ...e o texto "Toca em ..." a cada 20 segundos.
        refreshTimer = new Timeline(new KeyFrame(Duration.seconds(20), e -> alarmList.refresh()));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();

        // O Navigator recarrega o FXML a cada navegação: ao sair da cena, soltamos o que ficou preso.
        alarmList.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                service.removeChangeListener(changeListener);
                refreshTimer.stop();
            }
        });
    }

    @FXML
    private void newAlarm() {
        openEditor(null);
    }

    private void openEditor(Alarm existing) {
        Window owner = alarmList.getScene().getWindow();
        try {
            AlarmEditorController.Result result = AlarmEditorController.show(owner, existing);
            switch (result.outcome()) {
                case SAVED -> {
                    if (existing == null) {
                        service.add(result.alarm());
                    } else {
                        service.update(result.alarm());
                    }
                }
                case DELETED -> service.remove(existing);
                case CANCELLED -> { }
            }
        } catch (IOException e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao abrir o editor de alarme", e);
            Dialogs.error("Alarme", "Não foi possível abrir o editor de alarme.");
        }
    }

    /** Célula da lista: carrega o alarmitem.fxml e liga ao alarme. */
    private class AlarmCell extends ListCell<Alarm> {
        private final AlarmItemController controller;

        AlarmCell() {
            try {
                FXMLLoader loader = new FXMLLoader(AlarmViewController.class.getResource(ITEM_FXML));
                loader.load();
                controller = loader.getController();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            setOnMouseClicked(e -> {
                if (!isEmpty() && getItem() != null) {
                    openEditor(getItem());
                }
            });
        }

        @Override
        protected void updateItem(Alarm alarm, boolean empty) {
            super.updateItem(alarm, empty);
            if (empty || alarm == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            controller.bind(alarm, a -> service.setEnabled(a, a.isEnabled()));
            controller.getRoot().prefWidthProperty().bind(getListView().widthProperty().subtract(30));
            setText(null);
            setGraphic(controller.getRoot());
        }
    }
}
