package com.sgr.utilitytools_v1.clock.alarm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AlarmStoreTest {

    @TempDir
    Path dir;

    @Test
    void missingFileLoadsEmptyList() throws Exception {
        assertTrue(new AlarmStore(dir.resolve("alarms.tsv")).load().isEmpty());
    }

    @Test
    void roundTripKeepsEverything() throws Exception {
        AlarmStore store = new AlarmStore(dir.resolve("sub/alarms.tsv"));
        Alarm a = new Alarm("id-1", LocalTime.of(6, 45), "Acordar\ttrabalho: café ☕", true,
                Set.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
        Alarm b = new Alarm("id-2", LocalTime.of(22, 0), "", false, Set.of());

        store.save(List.of(a, b));
        List<Alarm> loaded = store.load();

        assertEquals(2, loaded.size());
        assertEquals("id-1", loaded.get(0).getId());
        assertEquals(LocalTime.of(6, 45), loaded.get(0).getTime());
        assertEquals("Acordar\ttrabalho: café ☕", loaded.get(0).getLabel());
        assertTrue(loaded.get(0).isEnabled());
        assertEquals(Set.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), loaded.get(0).getRepeatDays());
        assertFalse(loaded.get(1).isEnabled());
        assertTrue(loaded.get(1).getRepeatDays().isEmpty());
    }

    @Test
    void invalidLinesAreIgnored() throws Exception {
        Path file = dir.resolve("alarms.tsv");
        Files.writeString(file, "lixo\n\nid-1\t07:00\ttrue\t\t\nid-2\t99:99\ttrue\t\t\n", StandardCharsets.UTF_8);

        List<Alarm> loaded = new AlarmStore(file).load();

        assertEquals(1, loaded.size());
        assertEquals("id-1", loaded.get(0).getId());
    }
}
