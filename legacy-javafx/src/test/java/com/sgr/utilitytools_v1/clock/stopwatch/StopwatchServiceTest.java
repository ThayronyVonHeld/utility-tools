package com.sgr.utilitytools_v1.clock.stopwatch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StopwatchServiceTest {

    private static final long MS = 1_000_000L;

    private long now;
    private StopwatchService service;

    @BeforeEach
    void setUp() {
        now = 0;
        service = new StopwatchService(() -> now);
    }

    @Test
    void measuresElapsedTimeAndPauseFreezesIt() {
        service.start();
        now += 1500 * MS;
        assertEquals(1500 * MS, service.getElapsedTime());

        service.pause();
        now += 5000 * MS;
        assertEquals(1500 * MS, service.getElapsedTime());
    }

    @Test
    void lapShowsTotalAndSplit() {
        service.start();
        now += 1000 * MS;
        service.nextLap();
        now += 2500 * MS;
        service.nextLap();

        assertEquals(2, service.getLaps().size());
        assertTrue(service.getLaps().get(0).contains("00:00:01.000 | +00:00:01.000"));
        assertTrue(service.getLaps().get(1).contains("00:00:03.500 | +00:00:02.500"));
    }

    @Test
    void resetClearsEverything() {
        service.start();
        now += 1000 * MS;
        service.nextLap();

        service.pause();
        service.reset();

        assertEquals(0, service.getElapsedTime());
        assertTrue(service.getLaps().isEmpty());
        assertFalse(service.isRunning());
    }
}
