package com.sgr.utilitytools_v1.clock.alarm;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AlarmTest {

    // 30/11/2026 é segunda-feira
    private static LocalDateTime at(int day, int hour, int minute) {
        return LocalDateTime.of(2026, 11, day, hour, minute);
    }

    @Test
    void oneShotAlarmRingsEveryDayAtItsMinute() {
        Alarm a = Alarm.create(LocalTime.of(7, 30), "", Set.of());
        assertTrue(a.ringsAt(at(30, 7, 30)));
        assertTrue(a.ringsAt(at(29, 7, 30)));
        assertFalse(a.ringsAt(at(30, 7, 31)));
    }

    @Test
    void repeatingAlarmRingsOnlyOnSelectedDays() {
        Alarm a = Alarm.create(LocalTime.of(7, 30), "", Set.of(DayOfWeek.MONDAY));
        assertTrue(a.ringsAt(at(30, 7, 30)));            // segunda
        assertFalse(a.ringsAt(LocalDateTime.of(2026, 12, 1, 7, 30))); // terça
    }

    @Test
    void disabledAlarmNeverRings() {
        Alarm a = new Alarm("x", LocalTime.of(7, 30), "", false, Set.of());
        assertFalse(a.ringsAt(at(30, 7, 30)));
        assertTrue(a.nextOccurrence(at(30, 7, 0)).isEmpty());
    }

    @Test
    void nextOccurrenceIsTodayWhenStillAhead() {
        Alarm a = Alarm.create(LocalTime.of(18, 0), "", Set.of());
        assertEquals(at(30, 18, 0), a.nextOccurrence(at(30, 7, 0)).orElseThrow());
    }

    @Test
    void nextOccurrenceIsTomorrowWhenAlreadyPassed() {
        Alarm a = Alarm.create(LocalTime.of(7, 0), "", Set.of());
        assertEquals(LocalDateTime.of(2026, 12, 1, 7, 0), a.nextOccurrence(at(30, 7, 0)).orElseThrow());
    }

    @Test
    void nextOccurrenceSkipsToTheNextSelectedDay() {
        Alarm a = Alarm.create(LocalTime.of(7, 0), "", Set.of(DayOfWeek.FRIDAY));
        // segunda 30/11 -> sexta 04/12
        assertEquals(LocalDateTime.of(2026, 12, 4, 7, 0), a.nextOccurrence(at(30, 8, 0)).orElseThrow());
    }

    @Test
    void nextOccurrenceForSameWeekdayPassedGoesToNextWeek() {
        Alarm a = Alarm.create(LocalTime.of(7, 0), "", Set.of(DayOfWeek.MONDAY));
        assertEquals(LocalDateTime.of(2026, 12, 7, 7, 0), a.nextOccurrence(at(30, 8, 0)).orElseThrow());
    }

    @Test
    void timeIsTruncatedToTheMinute() {
        Alarm a = Alarm.create(LocalTime.of(7, 30, 45), "", Set.of());
        assertEquals(LocalTime.of(7, 30), a.getTime());
    }

    @Test
    void describeUntilFormatsDurations() {
        assertEquals("menos de 1 min", Alarm.describeUntil(Duration.ZERO));
        assertEquals("1 min", Alarm.describeUntil(Duration.ofSeconds(20)));
        assertEquals("5 min", Alarm.describeUntil(Duration.ofMinutes(5)));
        assertEquals("1 h 30 min", Alarm.describeUntil(Duration.ofMinutes(90)));
        assertEquals("2 h", Alarm.describeUntil(Duration.ofHours(2)));
        assertEquals("1 d 2 h", Alarm.describeUntil(Duration.ofHours(26)));
    }

    @Test
    void repeatSummaryUsesFriendlyNames() {
        assertEquals("Uma vez", Alarm.create(LocalTime.NOON, "", Set.of()).repeatSummary());
        assertEquals("Todos os dias",
                Alarm.create(LocalTime.NOON, "", Set.of(DayOfWeek.values())).repeatSummary());
        assertEquals("Dias úteis", Alarm.create(LocalTime.NOON, "",
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)).repeatSummary());
        assertEquals("Fins de semana", Alarm.create(LocalTime.NOON, "",
                Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)).repeatSummary());
        assertEquals("Seg, Qua", Alarm.create(LocalTime.NOON, "",
                Set.of(DayOfWeek.WEDNESDAY, DayOfWeek.MONDAY)).repeatSummary());
    }

    @Test
    void displayNameFallsBackToAlarme() {
        assertEquals("Alarme", Alarm.create(LocalTime.NOON, "  ", Set.of()).displayName());
        assertEquals("Acordar", Alarm.create(LocalTime.NOON, " Acordar ", Set.of()).displayName());
    }
}
