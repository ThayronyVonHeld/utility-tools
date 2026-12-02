package com.sgr.utilitytools_v1.calendar;

import com.sgr.utilitytools_v1.util.AppPaths;
import com.sgr.utilitytools_v1.util.Json;
import com.sgr.utilitytools_v1.util.JsonFiles;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Eventos, tarefas e lembretes em arquivos JSON ({@code events.json}, {@code tasks.json}, {@code reminders.json}).
 * Lidos com um parser JSON completo: descrições com chaves, aspas ou barras invertidas não corrompem a agenda.
 * Registros ilegíveis são ignorados com aviso no log (o arquivo inteiro ilegível é preservado como cópia).
 */
public class LocalCalendarStore implements CalendarRepository {

    private static final System.Logger LOG = System.getLogger(LocalCalendarStore.class.getName());

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter D_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter T_FMT = DateTimeFormatter.ISO_LOCAL_TIME;

    private final Path eventsFile;
    private final Path tasksFile;
    private final Path remindersFile;

    public LocalCalendarStore() {
        this(defaultStoragePath());
    }

    public LocalCalendarStore(Path baseDirectory) {
        this.eventsFile = baseDirectory.resolve("events.json");
        this.tasksFile = baseDirectory.resolve("tasks.json");
        this.remindersFile = baseDirectory.resolve("reminders.json");
    }

    public static Path defaultStoragePath() {
        return AppPaths.resolve("calendar");
    }

    // ==================== EVENTS ====================

    @Override
    public synchronized List<CalendarEvent> findAllEvents() throws IOException {
        return readAll(eventsFile, "evento", LocalCalendarStore::eventFromJson);
    }

    @Override
    public synchronized CalendarEvent saveEvent(CalendarEvent event) throws IOException {
        List<CalendarEvent> all = findAllEvents();
        all.removeIf(e -> e.getId().equals(event.getId()));
        all.add(event);
        persistEvents(all);
        return event;
    }

    @Override
    public synchronized boolean deleteEventById(String id) throws IOException {
        List<CalendarEvent> all = findAllEvents();
        boolean removed = all.removeIf(e -> e.getId().equals(id));
        if (removed) persistEvents(all);
        return removed;
    }

    private void persistEvents(List<CalendarEvent> events) throws IOException {
        List<Map<String, Object>> objects = new ArrayList<>();
        for (CalendarEvent e : events) {
            // Lembretes seguem como texto "15,60" para continuar compatível com arquivos já gravados.
            String offsetsCsv = e.getLembretesMinutosAntes().stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", e.getId());
            o.put("titulo", e.getTitulo());
            o.put("descricao", e.getDescricao());
            o.put("local", e.getLocal());
            o.put("categoriaColor", e.getCategoriaColor());
            o.put("inicio", e.getInicio().format(DT_FMT));
            o.put("fim", e.getFim().format(DT_FMT));
            o.put("lembretesMinutosAntes", offsetsCsv);
            objects.add(o);
        }
        JsonFiles.writeObjects(eventsFile, objects);
    }

    private static CalendarEvent eventFromJson(Map<String, Object> f) {
        List<Integer> offsets = new ArrayList<>();
        Object raw = f.get("lembretesMinutosAntes");
        if (raw instanceof List<?> list) {                       // formato em lista (futuro)
            for (Object item : list) {
                if (item instanceof Number n) offsets.add(n.intValue());
            }
        } else if (raw instanceof String csv && !csv.isBlank()) { // formato atual: "15,60"
            for (String token : csv.split(",")) {
                if (!token.isBlank()) offsets.add(Integer.parseInt(token.trim()));
            }
        }
        return new CalendarEvent(
                required(f, "id"),
                Json.string(f, "titulo", ""),
                Json.string(f, "descricao", ""),
                Json.string(f, "local", ""),
                Json.string(f, "categoriaColor", "#2563EB"),
                LocalDateTime.parse(required(f, "inicio"), DT_FMT),
                LocalDateTime.parse(required(f, "fim"), DT_FMT),
                offsets
        );
    }

    // ==================== TASKS ====================

    @Override
    public synchronized List<CalendarTask> findAllTasks() throws IOException {
        return readAll(tasksFile, "tarefa", LocalCalendarStore::taskFromJson);
    }

    @Override
    public synchronized CalendarTask saveTask(CalendarTask task) throws IOException {
        List<CalendarTask> all = findAllTasks();
        all.removeIf(t -> t.getId().equals(task.getId()));
        all.add(task);
        persistTasks(all);
        return task;
    }

    @Override
    public synchronized boolean deleteTaskById(String id) throws IOException {
        List<CalendarTask> all = findAllTasks();
        boolean removed = all.removeIf(t -> t.getId().equals(id));
        if (removed) persistTasks(all);
        return removed;
    }

    private void persistTasks(List<CalendarTask> tasks) throws IOException {
        List<Map<String, Object>> objects = new ArrayList<>();
        for (CalendarTask t : tasks) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", t.getId());
            o.put("titulo", t.getTitulo());
            o.put("descricao", t.getDescricao());
            o.put("status", t.getStatus().name());
            o.put("priority", t.getPriority().name());
            o.put("prazoData", t.getPrazoData() != null ? t.getPrazoData().format(D_FMT) : "");
            o.put("prazoHora", t.getPrazoHora() != null ? t.getPrazoHora().format(T_FMT) : "");
            o.put("criadoEm", t.getCriadoEm().format(DT_FMT));
            objects.add(o);
        }
        JsonFiles.writeObjects(tasksFile, objects);
    }

    private static CalendarTask taskFromJson(Map<String, Object> f) {
        String rawDate = Json.string(f, "prazoData", "");
        String rawTime = Json.string(f, "prazoHora", "");
        return new CalendarTask(
                required(f, "id"),
                Json.string(f, "titulo", ""),
                Json.string(f, "descricao", ""),
                CalendarTask.Status.valueOf(Json.string(f, "status", "TODO")),
                CalendarTask.Priority.valueOf(Json.string(f, "priority", "MEDIUM")),
                rawDate.isBlank() ? null : LocalDate.parse(rawDate, D_FMT),
                rawTime.isBlank() ? null : LocalTime.parse(rawTime, T_FMT),
                LocalDateTime.parse(required(f, "criadoEm"), DT_FMT)
        );
    }

    // ==================== REMINDERS ====================

    @Override
    public synchronized List<Reminder> findAllReminders() throws IOException {
        return readAll(remindersFile, "lembrete", LocalCalendarStore::reminderFromJson);
    }

    @Override
    public synchronized void replaceRemindersForEvent(String eventId, List<Reminder> reminders) throws IOException {
        List<Reminder> all = findAllReminders();
        all.removeIf(r -> r.getEventId().equals(eventId));
        all.addAll(reminders);
        persistReminders(all);
    }

    @Override
    public synchronized void saveReminder(Reminder reminder) throws IOException {
        List<Reminder> all = findAllReminders();
        all.removeIf(r -> r.getId().equals(reminder.getId()));
        all.add(reminder);
        persistReminders(all);
    }

    @Override
    public synchronized void deleteRemindersByEventId(String eventId) throws IOException {
        List<Reminder> all = findAllReminders();
        if (all.removeIf(r -> r.getEventId().equals(eventId))) {
            persistReminders(all);
        }
    }

    private void persistReminders(List<Reminder> reminders) throws IOException {
        List<Map<String, Object>> objects = new ArrayList<>();
        for (Reminder r : reminders) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", r.getId());
            o.put("eventId", r.getEventId());
            o.put("titulo", r.getTitulo());
            o.put("horarioDisparo", r.getHorarioDisparo().format(DT_FMT));
            o.put("minutosAntecedencia", r.getMinutosAntecedencia());
            o.put("disparado", r.isDisparado());
            objects.add(o);
        }
        JsonFiles.writeObjects(remindersFile, objects);
    }

    private static Reminder reminderFromJson(Map<String, Object> f) {
        return new Reminder(
                required(f, "id"),
                required(f, "eventId"),
                Json.string(f, "titulo", ""),
                LocalDateTime.parse(required(f, "horarioDisparo"), DT_FMT),
                Json.integer(f, "minutosAntecedencia", 0),
                Json.bool(f, "disparado", false)
        );
    }

    // ==================== AUXILIARES ====================

    private static <T> List<T> readAll(Path file, String kind, Function<Map<String, Object>, T> mapper) throws IOException {
        List<T> result = new ArrayList<>();
        for (Map<String, Object> f : JsonFiles.readObjects(file)) {
            try {
                result.add(mapper.apply(f));
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Registro de " + kind + " ignorado por estar inválido: " + f, e);
            }
        }
        return result;
    }

    private static String required(Map<String, Object> f, String key) {
        String v = Json.string(f, key, null);
        if (v == null) throw new IllegalArgumentException("campo obrigatório ausente: " + key);
        return v;
    }
}
