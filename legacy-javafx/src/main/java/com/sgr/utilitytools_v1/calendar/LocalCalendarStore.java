package com.sgr.utilitytools_v1.calendar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class LocalCalendarStore implements CalendarRepository {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter D_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter T_FMT = DateTimeFormatter.ISO_LOCAL_TIME;

    private static final Pattern OBJECT_PATTERN = Pattern.compile("\\{[^{}]*}");
    private static final Pattern FIELD_PATTERN = Pattern.compile(
            "\"([^\"]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"\\\\])*)\"|(true|false)|(-?\\d+))"
    );

    private final Path baseDirectory;
    private final Path eventsFile;
    private final Path tasksFile;
    private final Path remindersFile;

    public LocalCalendarStore() {
        this(defaultStoragePath());
    }

    public LocalCalendarStore(Path baseDirectory) {
        this.baseDirectory = baseDirectory;
        this.eventsFile = baseDirectory.resolve("events.json");
        this.tasksFile = baseDirectory.resolve("tasks.json");
        this.remindersFile = baseDirectory.resolve("reminders.json");
    }

    public static Path defaultStoragePath() {
        return Paths.get(System.getProperty("user.home"), ".utility-tools", "calendar");
    }

    private synchronized void ensureFiles() throws IOException {
        Files.createDirectories(baseDirectory);
        if (Files.notExists(eventsFile)) writeAtomically(eventsFile, "[]\n");
        if (Files.notExists(tasksFile)) writeAtomically(tasksFile, "[]\n");
        if (Files.notExists(remindersFile)) writeAtomically(remindersFile, "[]\n");
    }

    // ==================== EVENTS ====================

    @Override
    public synchronized List<CalendarEvent> findAllEvents() throws IOException {
        ensureFiles();
        String json = Files.readString(eventsFile, StandardCharsets.UTF_8).trim();
        if (json.isEmpty() || "[]".equals(json)) return new ArrayList<>();

        List<CalendarEvent> result = new ArrayList<>();
        for (Map<String, String> f : parseObjects(json)) {
            if (!f.containsKey("id")) continue;
            List<Integer> offsets = new ArrayList<>();
            String rawOffsets = f.getOrDefault("lembretesMinutosAntes", "");
            if (!rawOffsets.isBlank()) {
                for (String token : rawOffsets.split(",")) {
                    if (!token.isBlank()) {
                        offsets.add(Integer.parseInt(token.trim()));
                    }
                }
            }
            result.add(new CalendarEvent(
                    f.get("id"),
                    f.get("titulo"),
                    f.getOrDefault("descricao", ""),
                    f.getOrDefault("local", ""),
                    f.getOrDefault("categoriaColor", "#2563EB"),
                    LocalDateTime.parse(f.get("inicio"), DT_FMT),
                    LocalDateTime.parse(f.get("fim"), DT_FMT),
                    offsets
            ));
        }
        return result;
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
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < events.size(); i++) {
            CalendarEvent e = events.get(i);
            String offsetsCsv = e.getLembretesMinutosAntes().stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));

            sb.append("  {\n")
                    .append("    \"id\": \"").append(escape(e.getId())).append("\",\n")
                    .append("    \"titulo\": \"").append(escape(e.getTitulo())).append("\",\n")
                    .append("    \"descricao\": \"").append(escape(e.getDescricao())).append("\",\n")
                    .append("    \"local\": \"").append(escape(e.getLocal())).append("\",\n")
                    .append("    \"categoriaColor\": \"").append(escape(e.getCategoriaColor())).append("\",\n")
                    .append("    \"inicio\": \"").append(e.getInicio().format(DT_FMT)).append("\",\n")
                    .append("    \"fim\": \"").append(e.getFim().format(DT_FMT)).append("\",\n")
                    .append("    \"lembretesMinutosAntes\": \"").append(escape(offsetsCsv)).append("\"\n")
                    .append("  }");
            if (i < events.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");
        writeAtomically(eventsFile, sb.toString());
    }

    // ==================== TASKS ====================

    @Override
    public synchronized List<CalendarTask> findAllTasks() throws IOException {
        ensureFiles();
        String json = Files.readString(tasksFile, StandardCharsets.UTF_8).trim();
        if (json.isEmpty() || "[]".equals(json)) return new ArrayList<>();

        List<CalendarTask> result = new ArrayList<>();
        for (Map<String, String> f : parseObjects(json)) {
            if (!f.containsKey("id")) continue;
            String rawDate = f.getOrDefault("prazoData", "");
            String rawTime = f.getOrDefault("prazoHora", "");
            LocalDate deadlineDate = rawDate.isBlank() ? null : LocalDate.parse(rawDate, D_FMT);
            LocalTime deadlineTime = rawTime.isBlank() ? null : LocalTime.parse(rawTime, T_FMT);

            result.add(new CalendarTask(
                    f.get("id"),
                    f.get("titulo"),
                    f.getOrDefault("descricao", ""),
                    CalendarTask.Status.valueOf(f.getOrDefault("status", "TODO")),
                    CalendarTask.Priority.valueOf(f.getOrDefault("priority", "MEDIUM")),
                    deadlineDate,
                    deadlineTime,
                    LocalDateTime.parse(f.get("criadoEm"), DT_FMT)
            ));
        }
        return result;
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
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < tasks.size(); i++) {
            CalendarTask t = tasks.get(i);
            String dStr = t.getPrazoData() != null ? t.getPrazoData().format(D_FMT) : "";
            String hStr = t.getPrazoHora() != null ? t.getPrazoHora().format(T_FMT) : "";

            sb.append("  {\n")
                    .append("    \"id\": \"").append(escape(t.getId())).append("\",\n")
                    .append("    \"titulo\": \"").append(escape(t.getTitulo())).append("\",\n")
                    .append("    \"descricao\": \"").append(escape(t.getDescricao())).append("\",\n")
                    .append("    \"status\": \"").append(t.getStatus().name()).append("\",\n")
                    .append("    \"priority\": \"").append(t.getPriority().name()).append("\",\n")
                    .append("    \"prazoData\": \"").append(dStr).append("\",\n")
                    .append("    \"prazoHora\": \"").append(hStr).append("\",\n")
                    .append("    \"criadoEm\": \"").append(t.getCriadoEm().format(DT_FMT)).append("\"\n")
                    .append("  }");
            if (i < tasks.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");
        writeAtomically(tasksFile, sb.toString());
    }

    // ==================== REMINDERS ====================

    @Override
    public synchronized List<Reminder> findAllReminders() throws IOException {
        ensureFiles();
        String json = Files.readString(remindersFile, StandardCharsets.UTF_8).trim();
        if (json.isEmpty() || "[]".equals(json)) return new ArrayList<>();

        List<Reminder> result = new ArrayList<>();
        for (Map<String, String> f : parseObjects(json)) {
            if (!f.containsKey("id")) continue;
            result.add(new Reminder(
                    f.get("id"),
                    f.get("eventId"),
                    f.get("titulo"),
                    LocalDateTime.parse(f.get("horarioDisparo"), DT_FMT),
                    Integer.parseInt(f.getOrDefault("minutosAntecedencia", "0")),
                    Boolean.parseBoolean(f.getOrDefault("disparado", "false"))
            ));
        }
        return result;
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
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < reminders.size(); i++) {
            Reminder r = reminders.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(escape(r.getId())).append("\",\n")
                    .append("    \"eventId\": \"").append(escape(r.getEventId())).append("\",\n")
                    .append("    \"titulo\": \"").append(escape(r.getTitulo())).append("\",\n")
                    .append("    \"horarioDisparo\": \"").append(r.getHorarioDisparo().format(DT_FMT)).append("\",\n")
                    .append("    \"minutosAntecedencia\": ").append(r.getMinutosAntecedencia()).append(",\n")
                    .append("    \"disparado\": ").append(r.isDisparado()).append("\n")
                    .append("  }");
            if (i < reminders.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");
        writeAtomically(remindersFile, sb.toString());
    }

    // ==================== JSON HELPERS ====================

    private void writeAtomically(Path target, String content) throws IOException {
        Files.createDirectories(baseDirectory);
        Path tmp = baseDirectory.resolve(target.getFileName().toString() + ".tmp");
        Files.writeString(tmp, content, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private List<Map<String, String>> parseObjects(String json) {
        List<Map<String, String>> list = new ArrayList<>();
        Matcher objMatcher = OBJECT_PATTERN.matcher(json);
        while (objMatcher.find()) {
            Map<String, String> map = new LinkedHashMap<>();
            Matcher fieldMatcher = FIELD_PATTERN.matcher(objMatcher.group());
            while (fieldMatcher.find()) {
                String key = fieldMatcher.group(1);
                String strVal = fieldMatcher.group(2);
                String boolVal = fieldMatcher.group(3);
                String numVal = fieldMatcher.group(4);
                if (strVal != null) map.put(key, unescape(strVal));
                else if (boolVal != null) map.put(key, boolVal);
                else map.put(key, numVal);
            }
            list.add(map);
        }
        return list;
    }




    private static String escape(String v) {
        if (v == null) return "";
        return v.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String unescape(String v) {
        return v.replace("\\t", "\t")
                .replace("\\r", "\r")
                .replace("\\n", "\n")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }
}