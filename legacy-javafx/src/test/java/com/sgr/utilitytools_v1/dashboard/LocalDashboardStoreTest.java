package com.sgr.utilitytools_v1.dashboard;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LocalDashboardStoreTest {

    @TempDir
    Path dir;

    @Test
    void firstRunCreatesAndReturnsDefaults() throws Exception {
        LocalDashboardStore store = new LocalDashboardStore(dir);

        assertEquals(DashboardShortcut.defaultShortcuts(), store.loadShortcuts());
        assertTrue(Files.exists(dir.resolve("shortcuts.json")));
    }

    @Test
    void customOrderRoundTrips() throws Exception {
        LocalDashboardStore store = new LocalDashboardStore(dir);
        List<DashboardShortcut> custom = List.of(DashboardShortcut.TIMER, DashboardShortcut.QUICK_NOTES);

        store.saveShortcuts(custom);

        assertEquals(custom, new LocalDashboardStore(dir).loadShortcuts());
    }

    @Test
    void unknownNamesAndDuplicatesAreIgnored() throws Exception {
        Files.writeString(dir.resolve("shortcuts.json"), "[\"TIMER\", \"ATALHO_REMOVIDO\", \"TIMER\", \"ALARMS\"]");

        assertEquals(List.of(DashboardShortcut.TIMER, DashboardShortcut.ALARMS),
                new LocalDashboardStore(dir).loadShortcuts());
    }

    @Test
    void corruptedFileFallsBackToDefaultsAndKeepsACopy() throws Exception {
        Files.writeString(dir.resolve("shortcuts.json"), "[\"TIMER\", ");

        assertEquals(DashboardShortcut.defaultShortcuts(), new LocalDashboardStore(dir).loadShortcuts());

        try (var files = Files.list(dir)) {
            assertTrue(files.anyMatch(p -> p.getFileName().toString().startsWith("shortcuts.json.corrompido-")));
        }
    }

    @Test
    void quickNotesOpensItsOwnDialogWhileOthersHaveAScreen() {
        assertTrue(DashboardShortcut.QUICK_NOTES.targetView().isEmpty());
        assertTrue(DashboardShortcut.CALENDAR_AGENDA.targetView().isPresent());
        assertTrue(DashboardShortcut.DOCUMENTS.targetView().isPresent());
    }
}
