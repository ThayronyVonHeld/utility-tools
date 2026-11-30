package com.sgr.utilitytools_v1.clock;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.util.Duration;

/**
 * Relógio central que emite "ticks" para os serviços de tempo.
 * O tick serve apenas como gatilho de atualização: os serviços calculam o tempo real
 * com System.nanoTime(), então não acumulam atraso. O contador é long para não estourar.
 */
public class ClockService {

    private static ClockService instance;

    private final LongProperty tick = new SimpleLongProperty(0);
    private Timeline timeline;

    private ClockService() {
        setupTimeline();
    }

    public static ClockService getInstance() {
        if (instance == null) {
            instance = new ClockService();
        }
        return instance;
    }

    private void setupTimeline() {
        timeline = new Timeline(
                new KeyFrame(Duration.millis(10), e -> onTick())
        );
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    private void onTick() {
        tick.set(tick.get() + 1);
    }

    public LongProperty tickProperty() {
        return tick;
    }

    public long getTick() {
        return tick.get();
    }

    public void start() {
        if (timeline != null) timeline.play();
    }

    public void stop() {
        if (timeline != null) timeline.stop();
    }
}
