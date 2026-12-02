package com.sgr.utilitytools_v1.quicknotes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class QuickNotesServiceTest {

    @TempDir
    Path dir;

    private LocalDateTime now;
    private LocalQuickNotesStore store;
    private QuickNotesService service;

    @BeforeEach
    void setUp() {
        now = LocalDateTime.of(2026, 11, 30, 8, 0);
        store = new LocalQuickNotesStore(dir);
        service = new QuickNotesService(store, () -> now);
    }

    @Test
    void editingCreatesANewVersionAndKeepsCreationDate() throws Exception {
        QuickNote created = service.createOrUpdate(null, "  IP do servidor  ", " 10.0.0.1 ", false);
        assertEquals("IP do servidor", created.getTitle());
        assertEquals("10.0.0.1", created.getContent());

        now = now.plusHours(2);
        QuickNote edited = service.createOrUpdate(created.getId(), "IP", "10.0.0.2", true);

        assertNotSame(created, edited);
        assertEquals(created.getId(), edited.getId());
        assertEquals(created.getCreatedAt(), edited.getCreatedAt());
        assertEquals(now, edited.getUpdatedAt());
        assertTrue(edited.isPinned());
        // o objeto antigo não foi alterado "por fora"
        assertEquals("IP do servidor", created.getTitle());
        assertFalse(created.isPinned());
    }

    @Test
    void blankTitleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.createOrUpdate(null, "  ", "x", false));
    }

    @Test
    void pinnedNotesComeFirstThenMostRecent() throws Exception {
        QuickNote old = service.createOrUpdate(null, "antiga", "", false);
        now = now.plusMinutes(5);
        QuickNote recent = service.createOrUpdate(null, "recente", "", false);
        now = now.plusMinutes(5);
        QuickNote pinned = service.createOrUpdate(null, "fixada", "", true);

        var sorted = service.listAllSorted();

        assertEquals(pinned.getId(), sorted.get(0).getId());
        assertEquals(recent.getId(), sorted.get(1).getId());
        assertEquals(old.getId(), sorted.get(2).getId());
        assertEquals(1, service.getRecentNotes(1).size());
    }

    @Test
    void searchFindsTitleOrContentIgnoringCase() throws Exception {
        service.createOrUpdate(null, "VPN", "usuario ${USER}", false);
        service.createOrUpdate(null, "Outra", "nada", false);

        assertEquals(1, service.search("vpn").size());
        assertEquals(1, service.search("${user}").size());
        assertEquals(2, service.search("  ").size());
    }

    @Test
    void deleteRemovesTheNote() throws Exception {
        QuickNote n = service.createOrUpdate(null, "x", "", false);
        service.deleteNote(n.getId());
        assertTrue(service.listAllSorted().isEmpty());
    }
}
