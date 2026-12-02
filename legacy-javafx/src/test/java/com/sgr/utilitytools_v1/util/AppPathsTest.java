package com.sgr.utilitytools_v1.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppPathsTest {

    @TempDir
    Path home;

    @Test
    void dataRootIsASingleFolderInsideHome() {
        assertEquals(home.resolve(".utilitytools"), AppPaths.dataRoot(home));
    }

    @Test
    void movesLegacyFolderContentsToTheNewRoot() throws Exception {
        Path legacy = home.resolve(".utility-tools");
        Files.createDirectories(legacy.resolve("calendar"));
        Files.writeString(legacy.resolve("calendar/events.json"), "[]");
        Files.createDirectories(legacy.resolve("quicknotes"));
        Files.writeString(legacy.resolve("quicknotes/notes.json"), "[]");

        int moved = AppPaths.migrateLegacyData(home);

        assertEquals(2, moved);
        assertTrue(Files.exists(home.resolve(".utilitytools/calendar/events.json")));
        assertTrue(Files.exists(home.resolve(".utilitytools/quicknotes/notes.json")));
        assertFalse(Files.exists(legacy), "pasta antiga vazia deve ser removida");
    }

    @Test
    void neverOverwritesExistingData() throws Exception {
        Files.createDirectories(home.resolve(".utilitytools/calendar"));
        Files.writeString(home.resolve(".utilitytools/calendar/events.json"), "NOVO");
        Path legacy = home.resolve(".utility-tools");
        Files.createDirectories(legacy.resolve("calendar"));
        Files.writeString(legacy.resolve("calendar/events.json"), "ANTIGO");

        int moved = AppPaths.migrateLegacyData(home);

        assertEquals(0, moved);
        assertEquals("NOVO", Files.readString(home.resolve(".utilitytools/calendar/events.json")));
        assertEquals("ANTIGO", Files.readString(legacy.resolve("calendar/events.json")));
    }

    @Test
    void doesNothingWithoutLegacyFolder() {
        assertEquals(0, AppPaths.migrateLegacyData(home));
        assertFalse(Files.exists(home.resolve(".utilitytools")));
    }
}
