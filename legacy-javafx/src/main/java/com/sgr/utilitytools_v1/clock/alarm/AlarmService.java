package com.sgr.utilitytools_v1.clock.alarm;

import com.sgr.utilitytools_v1.clock.ClockService;
import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Gerencia os alarmes: lista, persistência e disparo.
 * A cada tick do ClockService verifica se o minuto mudou; só nesse momento avalia os alarmes.
 * Alarmes sem repetição se desligam depois de tocar. A soneca reagenda um toque avulso.
 */
public class AlarmService {

    private static final System.Logger LOG = System.getLogger(AlarmService.class.getName());

    private record Snooze(Alarm alarm, LocalDateTime at) {}

    private static AlarmService instance;

    private final ObservableList<Alarm> alarms = FXCollections.observableArrayList();
    private final AlarmStore store;
    private final Supplier<LocalDateTime> now;
    private final List<Consumer<Alarm>> alarmListeners = new ArrayList<>();
    private final List<Runnable> changeListeners = new ArrayList<>();
    private final List<Snooze> snoozes = new ArrayList<>();
    private LocalDateTime lastMinute;

    private AlarmService() {
        this(new AlarmStore(AlarmStore.defaultPath()), LocalDateTime::now);
        load();
        ClockService.getInstance().tickProperty().addListener((obs, oldVal, newVal) -> tick());
    }

    /** Construtor para testes: permite injetar o arquivo e o relógio. */
    AlarmService(AlarmStore store, Supplier<LocalDateTime> now) {
        this.store = store;
        this.now = now;
    }

    public static AlarmService getInstance() {
        if (instance == null) {
            instance = new AlarmService();
        }
        return instance;
    }

    // ---------- Lista ----------

    public ObservableList<Alarm> getAlarms() {
        return alarms;
    }

    void load() {
        try {
            alarms.setAll(store.load());
            sort();
        } catch (IOException e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao ler os alarmes", e);
            Dialogs.error("Alarmes", "Não foi possível ler os alarmes salvos.");
        }
    }

    public void add(Alarm alarm) {
        alarms.add(alarm);
        sortAndSave();
    }

    /** Substitui o alarme que tem o mesmo id. */
    public void update(Alarm replacement) {
        for (int i = 0; i < alarms.size(); i++) {
            if (alarms.get(i).getId().equals(replacement.getId())) {
                alarms.set(i, replacement);
                break;
            }
        }
        snoozes.removeIf(s -> s.alarm().getId().equals(replacement.getId()));
        sortAndSave();
    }

    public void remove(Alarm alarm) {
        alarms.removeIf(a -> a.getId().equals(alarm.getId()));
        snoozes.removeIf(s -> s.alarm().getId().equals(alarm.getId()));
        save();
        fireChanged();
    }

    public void setEnabled(Alarm alarm, boolean enabled) {
        alarm.setEnabled(enabled);
        if (!enabled) {
            snoozes.removeIf(s -> s.alarm().getId().equals(alarm.getId()));
        }
        save();
        fireChanged();
    }

    // ---------- Listeners ----------

    /** Chamado (na thread do JavaFX) quando um alarme toca. */
    public void addAlarmListener(Consumer<Alarm> listener) {
        alarmListeners.add(listener);
    }

    /** Chamado quando algum alarme mudou de estado por conta própria (ex.: desligou após tocar). */
    public void addChangeListener(Runnable listener) {
        changeListeners.add(listener);
    }

    public void removeChangeListener(Runnable listener) {
        changeListeners.remove(listener);
    }

    // ---------- Disparo ----------

    /** Adia o alarme: toca de novo daqui a {@code minutes} minutos. */
    public void snooze(Alarm alarm, int minutes) {
        LocalDateTime at = now.get().truncatedTo(ChronoUnit.MINUTES).plusMinutes(minutes);
        snoozes.add(new Snooze(alarm, at));
    }

    /** Chamado a cada tick do ClockService. */
    void tick() {
        LocalDateTime current = now.get().truncatedTo(ChronoUnit.MINUTES);
        if (current.equals(lastMinute)) {
            return;
        }
        lastMinute = current;
        checkMinute(current);
    }

    private void checkMinute(LocalDateTime minute) {
        List<Alarm> toRing = new ArrayList<>();
        for (Alarm a : alarms) {
            if (a.ringsAt(minute)) {
                toRing.add(a);
            }
        }

        List<Snooze> due = snoozes.stream().filter(s -> !s.at().isAfter(minute)).toList();
        snoozes.removeAll(due);

        boolean stateChanged = false;
        for (Alarm a : toRing) {
            if (!a.isRepeating()) {
                a.setEnabled(false);
                stateChanged = true;
            }
        }
        if (stateChanged) {
            save();
            fireChanged();
        }

        for (Alarm a : toRing) {
            ring(a);
        }
        for (Snooze s : due) {
            ring(s.alarm());
        }
    }

    private void ring(Alarm alarm) {
        for (Consumer<Alarm> l : new ArrayList<>(alarmListeners)) {
            l.accept(alarm);
        }
    }

    // ---------- Internos ----------

    private void sort() {
        alarms.sort(Comparator.comparing(Alarm::getTime).thenComparing(Alarm::getId));
    }

    private void sortAndSave() {
        sort();
        save();
        fireChanged();
    }

    private void save() {
        try {
            store.save(new ArrayList<>(alarms));
        } catch (IOException e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao salvar os alarmes", e);
            Dialogs.error("Alarmes", "Não foi possível salvar os alarmes no disco.");
        }
    }

    private void fireChanged() {
        for (Runnable l : new ArrayList<>(changeListeners)) {
            l.run();
        }
    }
}
