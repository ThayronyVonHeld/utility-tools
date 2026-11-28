package com.sgr.utilitytools_v1.clock;

import java.util.Locale;

/** Formatação de tempo compartilhada por Timer e Stopwatch. */
public final class TimeFormat {

    private TimeFormat() {}

    /** Formata nanossegundos como HH:MM:SS.mmm. Valores negativos viram zero. */
    public static String hmsMillis(long nanos) {
        long millis = Math.max(0, nanos) / 1_000_000;
        long h = millis / 3_600_000;
        long m = (millis % 3_600_000) / 60_000;
        long s = (millis % 60_000) / 1_000;
        long ms = millis % 1_000;
        return String.format(Locale.ROOT, "%02d:%02d:%02d.%03d", h, m, s, ms);
    }

    /** Formata segundos como HH:MM:SS. Valores negativos viram zero. */
    public static String hms(int totalSeconds) {
        int t = Math.max(0, totalSeconds);
        return String.format(Locale.ROOT, "%02d:%02d:%02d", t / 3600, (t % 3600) / 60, t % 60);
    }
}
