package com.sgr.utilitytools_v1.clock.timer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TimerServiceTest {

    private static final long SEC = 1_000_000_000L;

    private long now;
    private TimerService service;

    @BeforeEach
    void setUp() {
        now = 0;
        service = new TimerService(() -> now);
    }

    @Test
    void countsDownUsingTheClockNotTickCount() {
        service.setInitialTime(10);
        service.start();

        now += 3 * SEC;
        service.update();

        assertEquals(7, service.getRemainingSeconds());
        assertEquals(0.7, service.getPreciseProgress(), 1e-9);
    }

    @Test
    void finishesExactlyAtZeroAndStopsRunning() {
        service.setInitialTime(2);
        service.start();

        now += 2 * SEC;
        service.update();

        assertEquals(0, service.getRemainingSeconds());
        assertFalse(service.isRunning());
        assertTrue(service.finishedProperty().get());
        assertEquals(0.0, service.getPreciseProgress(), 1e-9); // nunca negativo
    }

    @Test
    void pauseKeepsRemainingTimeAndResumeContinues() {
        service.setInitialTime(10);
        service.start();
        now += 4 * SEC;
        service.pause();

        now += 100 * SEC; // tempo parado não conta
        service.update();
        assertEquals(6, service.getRemainingSeconds());

        service.start();
        now += 6 * SEC;
        service.update();
        assertEquals(0, service.getRemainingSeconds());
        assertTrue(service.finishedProperty().get());
    }

    @Test
    void resetRestoresTotalAndClearsFinished() {
        service.setInitialTime(5);
        service.start();
        now += 5 * SEC;
        service.update();

        service.reset();

        assertEquals(5, service.getRemainingSeconds());
        assertFalse(service.finishedProperty().get());
    }

    @Test
    void doesNotStartWithZeroTime() {
        service.start();
        assertFalse(service.isRunning());
    }

    @Test
    void selectedTotalSecondsCombinesSelector() {
        service.setH(1);
        service.setM(2);
        service.setS(3);
        assertEquals(3723, service.selectedTotalSeconds());
    }
}
