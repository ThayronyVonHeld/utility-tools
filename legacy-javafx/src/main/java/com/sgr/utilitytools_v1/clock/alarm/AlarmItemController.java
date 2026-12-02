package com.sgr.utilitytools_v1.clock.alarm;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Consumer;

/** Uma linha da lista de alarmes. */
public class AlarmItemController {

    @FXML private HBox itemRoot;
    @FXML private Label lblTime;
    @FXML private Label lblName;
    @FXML private Label lblInfo;
    @FXML private ToggleButton toggle;

    private Alarm alarm;
    private Consumer<Alarm> onToggle;

    @FXML
    public void initialize() {
        // Clicar no interruptor não deve abrir o editor (o clique "sobe" para a célula da lista).
        toggle.setOnMouseClicked(MouseEvent::consume);
    }

    public HBox getRoot() {
        return itemRoot;
    }

    public void bind(Alarm alarm, Consumer<Alarm> onToggle) {
        this.alarm = alarm;
        this.onToggle = onToggle;

        lblTime.setText(String.format("%02d:%02d", alarm.getTime().getHour(), alarm.getTime().getMinute()));
        lblName.setText(alarm.displayName() + "  ·  " + alarm.repeatSummary());
        toggle.setSelected(alarm.isEnabled()); // setSelected não dispara onAction
        itemRoot.setOpacity(alarm.isEnabled() ? 1.0 : 0.55);

        Optional<LocalDateTime> next = alarm.nextOccurrence(LocalDateTime.now());
        lblInfo.setText(next
                .map(dt -> "Toca em " + Alarm.describeUntil(Duration.between(LocalDateTime.now(), dt)))
                .orElse("Desativado"));
    }

    @FXML
    private void onToggle() {
        if (alarm != null && onToggle != null) {
            alarm.setEnabled(toggle.isSelected());
            onToggle.accept(alarm);
        }
    }
}
