package com.sgr.utilitytools_v1.clock.alarm;

import com.sgr.utilitytools_v1.util.ScrollStepper;
import com.sgr.utilitytools_v1.util.Theme;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Janela de criar/editar alarme. Hora e minuto podem ser ajustados pelos botões
 * ou pela roda do mouse (passando o mouse sobre a coluna da hora ou do minuto).
 */
public class AlarmEditorController {

    public enum Outcome { SAVED, DELETED, CANCELLED }

    public record Result(Outcome outcome, Alarm alarm) {}

    private static final String FXML = "/com/sgr/utilitytools_v1/clock/alarm/alarmeditor.fxml";

    @FXML private Label lblTitle;
    @FXML private Label lblHour;
    @FXML private Label lblMinute;
    @FXML private Label lblPreview;
    @FXML private Label lblErro;
    @FXML private VBox hourBox;
    @FXML private VBox minuteBox;
    @FXML private TextField txtLabel;
    @FXML private CheckBox chkRepeat;
    @FXML private HBox daysBox;
    @FXML private Button btnDelete;

    private final ScrollStepper hourScroll = new ScrollStepper(40);
    private final ScrollStepper minuteScroll = new ScrollStepper(40);
    private final List<ToggleButton> dayButtons = new ArrayList<>(); // mesma ordem de Alarm.WEEK_ORDER

    private Stage stage;
    private Alarm editing;
    private int hour;
    private int minute;
    private Outcome outcome = Outcome.CANCELLED;
    private Alarm result;

    /** Abre a janela (modal) e devolve o que o usuário decidiu. {@code existing} null = novo alarme. */
    public static Result show(Window owner, Alarm existing) throws IOException {
        FXMLLoader loader = new FXMLLoader(AlarmEditorController.class.getResource(FXML));
        Parent root = loader.load();
        AlarmEditorController controller = loader.getController();
        controller.init(existing);

        Stage stage = new Stage(StageStyle.UTILITY);
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(existing == null ? "Novo alarme" : "Editar alarme");
        stage.setResizable(false);
        Scene scene = new Scene(root);
        Theme.apply(scene);
        stage.setScene(scene);
        controller.stage = stage;
        stage.showAndWait();

        return new Result(controller.outcome, controller.result);
    }

    @FXML
    public void initialize() {
        for (Node n : daysBox.getChildren()) {
            if (n instanceof ToggleButton tb) {
                dayButtons.add(tb);
                tb.selectedProperty().addListener((obs, oldVal, newVal) -> updatePreview());
            }
        }
        daysBox.disableProperty().bind(chkRepeat.selectedProperty().not());
        chkRepeat.selectedProperty().addListener((obs, oldVal, newVal) -> updatePreview());

        // Roda do mouse: para cima soma, para baixo subtrai.
        hourBox.setOnScroll(e -> {
            int steps = hourScroll.steps(e.getDeltaY());
            if (steps != 0) changeHour(steps);
            e.consume();
        });
        minuteBox.setOnScroll(e -> {
            int steps = minuteScroll.steps(e.getDeltaY());
            if (steps != 0) changeMinute(steps);
            e.consume();
        });
    }

    private void init(Alarm existing) {
        this.editing = existing;

        LocalTime time = existing != null ? existing.getTime() : LocalTime.now();
        hour = time.getHour();
        minute = time.getMinute();

        Set<DayOfWeek> days = existing != null ? existing.getRepeatDays() : Set.of();
        chkRepeat.setSelected(!days.isEmpty());
        for (int i = 0; i < dayButtons.size(); i++) {
            dayButtons.get(i).setSelected(days.contains(Alarm.WEEK_ORDER.get(i)));
        }

        txtLabel.setText(existing != null ? existing.getLabel() : "");
        lblTitle.setText(existing == null ? "Novo Alarme" : "Editar Alarme");
        btnDelete.setVisible(existing != null);
        btnDelete.setManaged(existing != null);
        lblErro.setText("");
        refreshTime();
    }

    // ---------- Hora e minuto ----------

    @FXML private void hourUp() { changeHour(1); }
    @FXML private void hourDown() { changeHour(-1); }
    @FXML private void minuteUp() { changeMinute(1); }
    @FXML private void minuteDown() { changeMinute(-1); }

    private void changeHour(int delta) {
        hour = Math.floorMod(hour + delta, 24);
        refreshTime();
    }

    private void changeMinute(int delta) {
        minute = Math.floorMod(minute + delta, 60);
        refreshTime();
    }

    private void refreshTime() {
        lblHour.setText(String.format("%02d", hour));
        lblMinute.setText(String.format("%02d", minute));
        updatePreview();
    }

    private Set<DayOfWeek> selectedDays() {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        if (chkRepeat.isSelected()) {
            for (int i = 0; i < dayButtons.size(); i++) {
                if (dayButtons.get(i).isSelected()) {
                    days.add(Alarm.WEEK_ORDER.get(i));
                }
            }
        }
        return days;
    }

    private void updatePreview() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next = Alarm.nextOccurrence(LocalTime.of(hour, minute), selectedDays(), now);
        lblPreview.setText("Toca em " + Alarm.describeUntil(Duration.between(now, next)));
        lblErro.setText("");
    }

    // ---------- Ações ----------

    @FXML
    private void save() {
        Set<DayOfWeek> days = selectedDays();
        if (chkRepeat.isSelected() && days.isEmpty()) {
            lblErro.setText("Selecione ao menos um dia para repetir.");
            return;
        }
        String id = editing != null ? editing.getId() : UUID.randomUUID().toString();
        result = new Alarm(id, LocalTime.of(hour, minute), txtLabel.getText(), true, days);
        outcome = Outcome.SAVED;
        stage.close();
    }

    @FXML
    private void delete() {
        outcome = Outcome.DELETED;
        stage.close();
    }

    @FXML
    private void cancel() {
        outcome = Outcome.CANCELLED;
        stage.close();
    }
}
