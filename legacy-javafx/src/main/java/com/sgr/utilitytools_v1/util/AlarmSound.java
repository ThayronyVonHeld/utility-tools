package com.sgr.utilitytools_v1.util;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class AlarmSound {

    private static final System.Logger LOG = System.getLogger(AlarmSound.class.getName());
    private static final float SAMPLE_RATE = 44_100f;

    private static final long PLAY_ONCE_DURATION_MS = 2_000L;

    private static final AlarmSound INSTANCE = new AlarmSound();

    private static final ScheduledExecutorService RELEASE_SCHEDULER =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "alarm-sound-auto-release");
                t.setDaemon(true);
                return t;
            });

    private final AtomicInteger users = new AtomicInteger();
    private volatile boolean playing;

    public AlarmSound() {
    }

    public static AlarmSound getInstance() {
        return INSTANCE;
    }

    public void playOnce() {
        acquire();
        try {
            RELEASE_SCHEDULER.schedule(() -> {
                try {
                    release();
                } catch (Throwable ignored) {
                }
            }, PLAY_ONCE_DURATION_MS, TimeUnit.MILLISECONDS);
        } catch (Throwable e) {
            // Scheduler indisponível: libera na hora para não vazar o contador.
            try {
                release();
            } catch (Throwable ignored) {
            }
        }
    }

    public synchronized void acquire() {
        if (users.getAndIncrement() == 0) {
            playing = true;
            Thread t = new Thread(this::loop, "alarm-sound");
            t.setDaemon(true);
            t.start();
        }
    }

    public synchronized void release() {
        if (users.get() > 0 && users.decrementAndGet() == 0) {
            playing = false;
        }
    }

    private void loop() {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
            line.start();

            byte[] beep = tone(880, 180);
            byte[] shortGap = silence(120);
            byte[] longGap = silence(900);

            while (playing) {
                for (int i = 0; i < 3 && playing; i++) {
                    line.write(beep, 0, beep.length);
                    line.write(shortGap, 0, shortGap.length);
                }
                if (playing) {
                    line.write(longGap, 0, longGap.length);
                }
            }
            line.stop();
            line.flush();
        } catch (Exception e) {
            LOG.log(System.Logger.Level.WARNING, "Sem saída de áudio; usando o beep do sistema", e);
            fallbackBeep();
        }
    }

    private void fallbackBeep() {
        while (playing) {
            try {
                java.awt.Toolkit.getDefaultToolkit().beep();
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                return;
            }
        }
    }

    private static byte[] tone(double hz, int millis) {
        int samples = (int) (SAMPLE_RATE * millis / 1000);
        byte[] data = new byte[samples * 2];
        double fadeSamples = SAMPLE_RATE * 0.005;
        for (int i = 0; i < samples; i++) {
            double fade = Math.min(1.0, Math.min(i, samples - i) / fadeSamples);
            short value = (short) (Math.sin(2 * Math.PI * hz * i / SAMPLE_RATE) * 12_000 * fade);
            data[2 * i] = (byte) value;
            data[2 * i + 1] = (byte) (value >> 8);
        }
        return data;
    }

    private static byte[] silence(int millis) {
        return new byte[(int) (SAMPLE_RATE * millis / 1000) * 2];
    }
}