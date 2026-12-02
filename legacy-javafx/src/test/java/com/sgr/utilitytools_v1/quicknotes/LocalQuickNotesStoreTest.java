package com.sgr.utilitytools_v1.quicknotes;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LocalQuickNotesStoreTest {

    @TempDir
    Path dir;

    private static final LocalDateTime T = LocalDateTime.of(2026, 11, 30, 8, 15, 30);

    @Test
    void notesWithBracesAreNeverLost() throws Exception {
        LocalQuickNotesStore store = new LocalQuickNotesStore(dir);
        store.save(new QuickNote("a", "PATH", "export PATH=${HOME}/bin", false, T, T));
        store.save(new QuickNote("b", "JSON", "{\"chave\": [1, 2, {\"x\": 3}]}", true, T, T));
        store.save(new QuickNote("c", "Simples", "texto", false, T, T));

        List<QuickNote> loaded = store.findAll();

        assertEquals(3, loaded.size());
        assertEquals("export PATH=${HOME}/bin", store.findById("a").orElseThrow().getContent());
        assertEquals("{\"chave\": [1, 2, {\"x\": 3}]}", store.findById("b").orElseThrow().getContent());
    }

    @Test
    void backslashesQuotesAndNewlinesRoundTrip() throws Exception {
        LocalQuickNotesStore store = new LocalQuickNotesStore(dir);
        String content = "C:\\temp\\new\ncmd /c \"dir\"\ttab \\n literal";
        store.save(new QuickNote("a", "Windows", content, false, T, T));

        assertEquals(content, new LocalQuickNotesStore(dir).findById("a").orElseThrow().getContent());
    }

    @Test
    void savingAgainDoesNotDropOtherNotes() throws Exception {
        LocalQuickNotesStore store = new LocalQuickNotesStore(dir);
        store.save(new QuickNote("a", "A", "${VAR}", false, T, T));
        store.save(new QuickNote("b", "B", "x", false, T, T));
        store.save(new QuickNote("b", "B2", "y", false, T, T)); // atualização

        List<QuickNote> loaded = store.findAll();
        assertEquals(2, loaded.size());
        assertEquals("B2", store.findById("b").orElseThrow().getTitle());
        assertEquals("${VAR}", store.findById("a").orElseThrow().getContent());
    }

    @Test
    void readsFilesWrittenByOlderVersions() throws Exception {
        Files.writeString(dir.resolve("notes.json"), """
                [
                  {
                    "id": "old-1",
                    "titulo": "Nota antiga",
                    "conteudo": "ping 10.0.0.1 {teste}",
                    "fixada": true,
                    "criadaEm": "2026-10-01T09:00:00",
                    "atualizadaEm": "2026-10-02T10:30:00"
                  }
                ]
                """);

        QuickNote note = new LocalQuickNotesStore(dir).findById("old-1").orElseThrow();

        assertEquals("Nota antiga", note.getTitle());
        assertEquals("ping 10.0.0.1 {teste}", note.getContent());
        assertTrue(note.isPinned());
        assertEquals(LocalDateTime.of(2026, 10, 2, 10, 30), note.getUpdatedAt());
    }

    @Test
    void deleteRemovesOnlyThatNote() throws Exception {
        LocalQuickNotesStore store = new LocalQuickNotesStore(dir);
        store.save(new QuickNote("a", "A", "", false, T, T));
        store.save(new QuickNote("b", "B", "", false, T, T));

        assertTrue(store.deleteById("a"));
        assertFalse(store.deleteById("a"));
        assertEquals(1, store.findAll().size());
    }

    @Test
    void invalidRecordIsSkippedWithoutBreakingTheRest() throws Exception {
        Files.writeString(dir.resolve("notes.json"),
                "[{\"id\":\"ok\",\"title\":\"T\",\"createdAt\":\"2026-11-30T08:00:00\"},{\"title\":\"sem id\"}]");

        List<QuickNote> loaded = new LocalQuickNotesStore(dir).findAll();

        assertEquals(1, loaded.size());
        assertEquals("ok", loaded.get(0).getId());
    }
}
