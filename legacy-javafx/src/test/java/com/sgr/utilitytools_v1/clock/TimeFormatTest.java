package com.sgr.utilitytools_v1.clock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @Test
    void formatsHoursMinutesSecondsMillis() {
        long nanos = (3_723_456L) * 1_000_000L; // 1h 02m 03s 456ms
        assertEquals("01:02:03.456", TimeFormat.hmsMillis(nanos));
    }

    @Test
    void negativeValuesBecomeZero() {
        assertEquals("00:00:00.000", TimeFormat.hmsMillis(-5));
        assertEquals("00:00:00", TimeFormat.hms(-1));
    }

    @Test
    void formatsSeconds() {
        assertEquals("01:01:01", TimeFormat.hms(3661));
    }
}
