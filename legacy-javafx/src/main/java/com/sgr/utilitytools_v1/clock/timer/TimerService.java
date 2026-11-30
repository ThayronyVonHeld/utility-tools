package com.sgr.utilitytools_v1.clock.timer;

import com.sgr.utilitytools_v1.clock.ClockService;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;

import java.util.function.LongSupplier;

/**
 * Serviço do temporizador. O tempo restante é calculado a partir do relógio do sistema
 * (nanoTime) e não contando ticks, então não atrasa mesmo que os ticks do JavaFX oscilem.
 */
public class TimerService {

    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private static TimerService instance;

    private final Timer timer = new Timer();
    private final LongSupplier clock;
    private final IntegerProperty remainingSecondsProp = new SimpleIntegerProperty(0);
    private final BooleanProperty finished = new SimpleBooleanProperty(false);

    private long remainingNanos;   // valid when paused
    private long endNanos;         // valid when running

    private TimerService() {
        this(System::nanoTime);
        ClockService.getInstance().tickProperty().addListener((obs, old, newVal) -> update());
    }

    /** Construtor para testes: permite injetar um relógio falso. */
    TimerService(LongSupplier clock) {
        this.clock = clock;
    }

    public static TimerService getInstance() {
        if (instance == null) instance = new TimerService();
        return instance;
    }

    public void setInitialTime(int totalSeconds) {
        timer.setTotalSeconds(totalSeconds);
        timer.setRemainingSeconds(totalSeconds);
        remainingNanos = totalSeconds * NANOS_PER_SECOND;
        remainingSecondsProp.set(totalSeconds);
        timer.setRunning(false);
        finished.set(false);
    }

    public void start() {
        if (timer.isRunning() || remainingNanos <= 0) return;
        finished.set(false);
        endNanos = clock.getAsLong() + remainingNanos;
        timer.setRunning(true);
    }

    public void pause() {
        if (!timer.isRunning()) return;
        remainingNanos = Math.max(0, endNanos - clock.getAsLong());
        timer.setRunning(false);
        syncSeconds();
    }

    public void reset() {
        timer.setRunning(false);
        remainingNanos = timer.getTotalSeconds() * NANOS_PER_SECOND;
        finished.set(false);
        syncSeconds();
    }

    /** Chamado a cada tick do ClockService. */
    void update() {
        if (!timer.isRunning()) return;

        long left = endNanos - clock.getAsLong();
        if (left <= 0) {
            remainingNanos = 0;
            timer.setRunning(false);
            syncSeconds();
            finished.set(true);
            return;
        }
        remainingNanos = left;
        syncSeconds();
    }

    /** Arredonda para cima: mostra 00:00:01 até o instante em que realmente zera. */
    private void syncSeconds() {
        int secs = (int) ((remainingNanos + NANOS_PER_SECOND - 1) / NANOS_PER_SECOND);
        timer.setRemainingSeconds(secs);
        remainingSecondsProp.set(secs);
    }

    public IntegerProperty remainingSecondsProperty() { return remainingSecondsProp; }

    /** Vira true quando o tempo chega a zero. Volta a false ao iniciar/zerar. */
    public BooleanProperty finishedProperty() { return finished; }

    public int getRemainingSeconds() { return remainingSecondsProp.get(); }
    public int getTotalSeconds() { return timer.getTotalSeconds(); }
    public boolean isRunning() { return timer.isRunning(); }

    /** Fração restante (1.0 = cheio, 0.0 = vazio), sempre entre 0 e 1. */
    public double getPreciseProgress() {
        long total = timer.getTotalSeconds() * NANOS_PER_SECOND;
        if (total <= 0) return 0;
        long left = timer.isRunning() ? Math.max(0, endNanos - clock.getAsLong()) : remainingNanos;
        return Math.min(1.0, (double) left / total);
    }

    // Seletor de tempo (horas/minutos/segundos escolhidos na tela)
    public int getHoras() { return timer.getHoras(); }
    public int getMinutos() { return timer.getMinutos(); }
    public int getSegundos() { return timer.getSegundos(); }

    public void setH(int h) { timer.setHoras(h); }
    public void setM(int m) { timer.setMinutos(m); }
    public void setS(int s) { timer.setSegundos(s); }

    /** Total em segundos do tempo escolhido no seletor. */
    public int selectedTotalSeconds() {
        return timer.getHoras() * 3600 + timer.getMinutos() * 60 + timer.getSegundos();
    }
}
