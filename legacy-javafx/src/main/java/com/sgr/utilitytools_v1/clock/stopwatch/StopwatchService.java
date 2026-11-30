package com.sgr.utilitytools_v1.clock.stopwatch;

import com.sgr.utilitytools_v1.clock.ClockService;
import com.sgr.utilitytools_v1.clock.TimeFormat;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.function.LongSupplier;

public class StopwatchService {

    private static StopwatchService instance;
    private final Stopwatch stopwatch = new Stopwatch();
    private final ObservableList<String> laps = FXCollections.observableArrayList();
    private final LongSupplier clock;
    private long lastLapElapsed = 0;

    private StopwatchService() {
        this(System::nanoTime);
        ClockService.getInstance().tickProperty().addListener((obs, oldVal, newVal) -> update());
    }

    /** Construtor para testes: permite injetar um relógio falso. */
    StopwatchService(LongSupplier clock) {
        this.clock = clock;
    }

    public static StopwatchService getInstance() {
        if (instance == null) {
            instance = new StopwatchService();
        }
        return instance;
    }

    public void start() {
        if (stopwatch.isRunning()) return;

        stopwatch.setStartTime(clock.getAsLong() - stopwatch.getElapsedTime());
        stopwatch.setRunning(true);
    }

    public void pause() {
        if (!stopwatch.isRunning()) return;

        stopwatch.setElapsedTime(clock.getAsLong() - stopwatch.getStartTime());
        stopwatch.setRunning(false);
    }

    public ObservableList<String> getLaps() {
        return laps;
    }

    /** Registra uma volta mostrando o tempo total e o parcial (desde a volta anterior). */
    public int nextLap() {
        int lap = stopwatch.getLap() + 1;
        stopwatch.setLap(lap);

        long total = getElapsedTime();
        long split = total - lastLapElapsed;
        lastLapElapsed = total;

        laps.add(String.format("Volta %-3d | %s | +%s",
                lap, TimeFormat.hmsMillis(total), TimeFormat.hmsMillis(split)));
        return lap;
    }

    public void reset() {
        stopwatch.setElapsedTime(0);
        stopwatch.setStartTime(clock.getAsLong());
        stopwatch.setLap(0);
        stopwatch.setRunning(false);
        lastLapElapsed = 0;
        laps.clear();
    }

    public void update() {
        if (stopwatch.isRunning()) {
            stopwatch.setElapsedTime(clock.getAsLong() - stopwatch.getStartTime());
        }
    }

    public long getElapsedTime() {
        if (stopwatch.isRunning()) {
            return clock.getAsLong() - stopwatch.getStartTime();
        }
        return stopwatch.getElapsedTime();
    }

    public boolean isRunning() {
        return stopwatch.isRunning();
    }
}
