package com.sgr.utilitytools_v1.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppPathsTest {

    @TempDir
    Path home;

    // ---------- descoberta da pasta Documentos ----------

    @Test
    void usesDocumentsWhenItExists() throws Exception {
        Files.createDirectories(home.resolve("Documents"));
        assertEquals(home.resolve("Documents"), AppPaths.documentsFolder(home));
        assertEquals(home.resolve("Documents/UtilityTools"), AppPaths.dataRoot(home));
    }

    @Test
    void usesPortugueseFolderNameWhenThatIsTheOneThatExists() throws Exception {
        Files.createDirectories(home.resolve("Documentos"));
        assertEquals(home.resolve("Documentos/UtilityTools"), AppPaths.dataRoot(home));
    }

    @Test
    void followsTheLinuxUserDirsConfiguration() throws Exception {
        Files.createDirectories(home.resolve("MeusPapeis"));
        Files.createDirectories(home.resolve(".config"));
        Files.writeString(home.resolve(".config/user-dirs.dirs"),
                "XDG_DESKTOP_DIR=\"$HOME/Desktop\"\nXDG_DOCUMENTS_DIR=\"$HOME/MeusPapeis\"\n");

        assertEquals(home.resolve("MeusPapeis"), AppPaths.documentsFolder(home));
    }

    @Test
    void fallsBackToDocumentsUnderHomeWhenNothingExistsYet() {
        assertEquals(home.resolve("Documents"), AppPaths.documentsFolder(home));
    }

    // ---------- migração das pastas antigas ----------

    @Test
    void movesBothLegacyFoldersIntoTheNewRoot() throws Exception {
        Path target = AppPaths.dataRoot(home);
        Path v2 = home.resolve(".utilitytools");
        Files.createDirectories(v2.resolve("documents/files"));
        Files.writeString(v2.resolve("documents/files/a.pdf"), "pdf");
        Files.writeString(v2.resolve("vault.dat"), "cofre");
        Path v1 = home.resolve(".utility-tools");
        Files.createDirectories(v1.resolve("calendar"));
        Files.writeString(v1.resolve("calendar/events.json"), "[]");

        int moved = AppPaths.migrateLegacyData(home, target);

        assertEquals(3, moved);
        assertEquals("pdf", Files.readString(target.resolve("documents/files/a.pdf")));
        assertEquals("cofre", Files.readString(target.resolve("vault.dat")));
        assertTrue(Files.exists(target.resolve("calendar/events.json")));
        assertFalse(Files.exists(v2), "pasta antiga vazia deve ser removida");
        assertFalse(Files.exists(v1), "pasta antiga vazia deve ser removida");
    }

    @Test
    void neverOverwritesExistingDataAndKeepsTheOldCopy() throws Exception {
        Path target = AppPaths.dataRoot(home);
        Files.createDirectories(target);
        Files.writeString(target.resolve("vault.dat"), "NOVO");
        Path legacy = home.resolve(".utilitytools");
        Files.createDirectories(legacy);
        Files.writeString(legacy.resolve("vault.dat"), "ANTIGO");
        Files.writeString(legacy.resolve("alarms.tsv"), "alarmes");

        int moved = AppPaths.migrateLegacyData(home, target);

        assertEquals(1, moved);
        assertEquals("NOVO", Files.readString(target.resolve("vault.dat")));
        assertEquals("ANTIGO", Files.readString(legacy.resolve("vault.dat")));
        assertEquals("alarmes", Files.readString(target.resolve("alarms.tsv")));
    }

    @Test
    void doesNothingWithoutLegacyFolders() {
        Path target = AppPaths.dataRoot(home);
        assertEquals(0, AppPaths.migrateLegacyData(home, target));
        assertFalse(Files.exists(target));
    }

    @Test
    void secondRunIsHarmless() throws Exception {
        Path target = AppPaths.dataRoot(home);
        Files.createDirectories(home.resolve(".utilitytools"));
        Files.writeString(home.resolve(".utilitytools/contacts.tsv"), "x");

        assertEquals(1, AppPaths.migrateLegacyData(home, target));
        assertEquals(0, AppPaths.migrateLegacyData(home, target));
        assertEquals("x", Files.readString(target.resolve("contacts.tsv")));
    }

    @Test
    void doesNotTouchAnythingWhenTheLegacyFolderIsTheTarget() throws Exception {
        Path legacy = home.resolve(".utilitytools");
        Files.createDirectories(legacy);
        Files.writeString(legacy.resolve("a.txt"), "a");

        assertEquals(0, AppPaths.migrateLegacyData(home, legacy));
        assertEquals("a", Files.readString(legacy.resolve("a.txt")));
    }

    @Test
    void dataDirPropertyOverridesTheDefaultLocation() {
        String previous = System.getProperty(AppPaths.DATA_DIR_PROPERTY);
        try {
            System.setProperty(AppPaths.DATA_DIR_PROPERTY, home.resolve("meus-dados").toString());
            assertEquals(home.resolve("meus-dados"), AppPaths.dataRoot());
            assertEquals(home.resolve("meus-dados/calendar"), AppPaths.resolve("calendar"));
        } finally {
            if (previous == null) System.clearProperty(AppPaths.DATA_DIR_PROPERTY);
            else System.setProperty(AppPaths.DATA_DIR_PROPERTY, previous);
        }
    }
}
