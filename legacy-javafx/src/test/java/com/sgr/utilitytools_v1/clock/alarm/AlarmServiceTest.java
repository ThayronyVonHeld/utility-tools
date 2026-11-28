package com.sgr.utilitytools_v1.clock.alarm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AlarmServiceTest {

    @TempDir
    Path dir;

    private LocalDateTime now;
    private AlarmStore store;
    private AlarmService service;
    private final List<Alarm> rang = new ArrayList<>();

    // 30/11/2026 é segunda-feira
    private static LocalDateTime t(int month, int day, int hour, int minute, int second) {
        return LocalDateTime.of(2026, month, day, hour, minute, second);
    }

    @BeforeEach
    void setUp() {
        now = t(11, 30, 7, 0, 0);
        store = new AlarmStore(dir.resolve("alarms.tsv"));
        service = new AlarmService(store, () -> now);
        service.addAlarmListener(rang::add);
    }

    @Test
    void oneShotAlarmRingsOnceAndTurnsItselfOff() throws Exception {
        Alarm a = Alarm.create(LocalTime.of(7, 30), "x", Set.of());
        service.add(a);

        now = t(11, 30, 7, 29, 59);
        service.tick();
        assertTrue(rang.isEmpty());

        now = t(11, 30, 7, 30, 0);
        service.tick();
        assertEquals(1, rang.size());
        assertFalse(a.isEnabled());

        now = t(11, 30, 7, 30, 40);
        service.tick();
        assertEquals(1, rang.size()); // mesmo minuto: não toca de novo

        // o estado "desligado" foi gravado em disco
        assertFalse(store.load().get(0).isEnabled());
    }

    @Test
    void repeatingAlarmRingsOnSelectedDaysAndStaysEnabled() {
        Alarm a = Alarm.create(LocalTime.of(7, 30), "", Set.of(DayOfWeek.MONDAY));
        service.add(a);

        now = t(12, 1, 7, 30, 0); // terça
        service.tick();
        assertTrue(rang.isEmpty());

        now = t(12, 7, 7, 30, 0); // segunda seguinte
        service.tick();
        assertEquals(1, rang.size());
        assertTrue(a.isEnabled());
    }

    @Test
    void disabledAlarmDoesNotRing() {
        Alarm a = Alarm.create(LocalTime.of(7, 30), "", Set.of());
        service.add(a);
        service.setEnabled(a, false);

        now = t(11, 30, 7, 30, 0);
        service.tick();

        assertTrue(rang.isEmpty());
    }

    @Test
    void snoozeRingsAgainAfterTheChosenMinutes() {
        Alarm a = Alarm.create(LocalTime.of(7, 30), "", Set.of());
        service.add(a);

        now = t(11, 30, 7, 30, 0);
        service.tick();
        assertEquals(1, rang.size());

        service.snooze(a, 5);

        now = t(11, 30, 7, 34, 59);
        service.tick();
        assertEquals(1, rang.size());

        now = t(11, 30, 7, 35, 0);
        service.tick();
        assertEquals(2, rang.size());

        now = t(11, 30, 7, 36, 0);
        service.tick();
        assertEquals(2, rang.size()); // a soneca toca uma vez só
    }

    @Test
    void changesArePersistedAndKeptSortedByTime() {
        Alarm late = Alarm.create(LocalTime.of(22, 0), "tarde", Set.of());
        Alarm early = Alarm.create(LocalTime.of(6, 0), "cedo", Set.of());
        service.add(late);
        service.add(early);

        assertEquals("cedo", service.getAlarms().get(0).getLabel());

        AlarmService reloaded = new AlarmService(store, () -> now);
        reloaded.load();
        assertEquals(2, reloaded.getAlarms().size());
        assertEquals("cedo", reloaded.getAlarms().get(0).getLabel());
    }

    @Test
    void updateReplacesByIdAndRemoveDeletes() {
        Alarm a = Alarm.create(LocalTime.of(6, 0), "antes", Set.of());
        service.add(a);

        service.update(new Alarm(a.getId(), LocalTime.of(8, 15), "depois", true, Set.of()));
        assertEquals(1, service.getAlarms().size());
        assertEquals("depois", service.getAlarms().get(0).getLabel());
        assertEquals(LocalTime.of(8, 15), service.getAlarms().get(0).getTime());

        service.remove(service.getAlarms().get(0));
        assertTrue(service.getAlarms().isEmpty());

        AlarmService reloaded = new AlarmService(store, () -> now);
        reloaded.load();
        assertTrue(reloaded.getAlarms().isEmpty());
    }

    @Test
    void changeListenersAreNotifiedWhenAnAlarmTurnsItselfOff() {
        int[] calls = {0};
        service.addChangeListener(() -> calls[0]++);
        service.add(Alarm.create(LocalTime.of(7, 30), "", Set.of()));
        int afterAdd = calls[0];

        now = t(11, 30, 7, 30, 0);
        service.tick();

        assertTrue(calls[0] > afterAdd);
    }
}
