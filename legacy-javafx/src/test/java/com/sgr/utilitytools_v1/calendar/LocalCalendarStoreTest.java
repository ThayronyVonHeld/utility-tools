package com.sgr.utilitytools_v1.calendar;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LocalCalendarStoreTest {

    @TempDir
    Path dir;

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 3, 9, 0);

    private static CalendarEvent event(String id, String description) {
        return new CalendarEvent(id, "Reunião " + id, description, "Sala {2}", "#2563EB",
                START, START.plusHours(1), List.of(15, 60));
    }

    @Test
    void eventDescriptionsWithBracesAndBackslashesSurvive() throws Exception {
        LocalCalendarStore store = new LocalCalendarStore(dir);
        String tricky = "Rodar script em C:\\scripts\\new e usar ${HOME} {a} [b]\nlinha 2";
        store.saveEvent(event("1", tricky));
        store.saveEvent(event("2", "simples"));

        List<CalendarEvent> loaded = new LocalCalendarStore(dir).findAllEvents();

        assertEquals(2, loaded.size());
        CalendarEvent first = loaded.stream().filter(e -> e.getId().equals("1")).findFirst().orElseThrow();
        assertEquals(tricky, first.getDescricao());
        assertEquals("Sala {2}", first.getLocal());
        assertEquals(List.of(15, 60), first.getLembretesMinutosAntes());
        assertEquals(START, first.getInicio());
    }

    @Test
    void updatingAndDeletingEventsKeepsTheOthers() throws Exception {
        LocalCalendarStore store = new LocalCalendarStore(dir);
        store.saveEvent(event("1", "a {x}"));
        store.saveEvent(event("2", "b"));
        store.saveEvent(event("2", "b atualizado"));

        assertEquals(2, store.findAllEvents().size());
        assertTrue(store.deleteEventById("1"));
        assertFalse(store.deleteEventById("1"));
        assertEquals("b atualizado", store.findAllEvents().get(0).getDescricao());
    }

    @Test
    void tasksRoundTripWithOptionalDeadline() throws Exception {
        LocalCalendarStore store = new LocalCalendarStore(dir);
        CalendarTask withDeadline = new CalendarTask("t1", "Backup", "rodar {job}\\n",
                CalendarTask.Status.TODO, CalendarTask.Priority.MEDIUM,
                LocalDate.of(2026, 12, 5), LocalTime.of(18, 30), START);
        CalendarTask noDeadline = new CalendarTask("t2", "Sem prazo", "",
                CalendarTask.Status.TODO, CalendarTask.Priority.MEDIUM, null, null, START);
        store.saveTask(withDeadline);
        store.saveTask(noDeadline);

        List<CalendarTask> loaded = store.findAllTasks();

        assertEquals(2, loaded.size());
        CalendarTask t1 = loaded.stream().filter(t -> t.getId().equals("t1")).findFirst().orElseThrow();
        assertEquals("rodar {job}\\n", t1.getDescricao());
        assertEquals(LocalDate.of(2026, 12, 5), t1.getPrazoData());
        assertEquals(LocalTime.of(18, 30), t1.getPrazoHora());
        CalendarTask t2 = loaded.stream().filter(t -> t.getId().equals("t2")).findFirst().orElseThrow();
        assertNull(t2.getPrazoData());
        assertNull(t2.getPrazoHora());
    }

    @Test
    void remindersRoundTripAndReplacePerEvent() throws Exception {
        LocalCalendarStore store = new LocalCalendarStore(dir);
        store.replaceRemindersForEvent("e1", List.of(
                new Reminder("r1", "e1", "Reunião {1}", START.minusMinutes(15), 15, false),
                new Reminder("r2", "e1", "Reunião {1}", START.minusMinutes(60), 60, true)));
        store.replaceRemindersForEvent("e2", List.of(
                new Reminder("r3", "e2", "Outra", START.minusMinutes(5), 5, false)));

        store.replaceRemindersForEvent("e1", List.of(
                new Reminder("r4", "e1", "Reunião {1}", START.minusMinutes(30), 30, false)));

        List<Reminder> all = store.findAllReminders();
        assertEquals(2, all.size());
        assertTrue(all.stream().anyMatch(r -> r.getId().equals("r3")));
        Reminder r4 = all.stream().filter(r -> r.getId().equals("r4")).findFirst().orElseThrow();
        assertEquals("Reunião {1}", r4.getTitulo());
        assertFalse(r4.isDisparado());

        store.deleteRemindersByEventId("e2");
        assertEquals(1, store.findAllReminders().size());
    }

    @Test
    void readsOfflineCsvAndListFormatsForReminderOffsets() throws Exception {
        Files.writeString(dir.resolve("events.json"), """
                [
                  {"id":"a","titulo":"CSV","descricao":"","local":"","categoriaColor":"#111111",
                   "inicio":"2026-12-03T09:00:00","fim":"2026-12-03T10:00:00","lembretesMinutosAntes":"10, 30"},
                  {"id":"b","titulo":"Lista","descricao":"","local":"","categoriaColor":"#111111",
                   "inicio":"2026-12-03T09:00:00","fim":"2026-12-03T10:00:00","lembretesMinutosAntes":[5, 15]},
                  {"id":"c","titulo":"Quebrado","inicio":"não é data","fim":"2026-12-03T10:00:00"}
                ]
                """);

        List<CalendarEvent> loaded = new LocalCalendarStore(dir).findAllEvents();

        assertEquals(2, loaded.size(), "o registro inválido é ignorado, os outros continuam");
        assertEquals(List.of(10, 30), loaded.get(0).getLembretesMinutosAntes());
        assertEquals(List.of(5, 15), loaded.get(1).getLembretesMinutosAntes());
    }
}
