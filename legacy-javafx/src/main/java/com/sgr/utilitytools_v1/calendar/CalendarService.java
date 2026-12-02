package com.sgr.utilitytools_v1.calendar;

import com.sgr.utilitytools_v1.notification.NotificationCenterService;
import com.sgr.utilitytools_v1.notification.NotificationSource;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class CalendarService {

    private static final System.Logger LOG = System.getLogger(CalendarService.class.getName());

    private static CalendarService instance;

    private final CalendarRepository repository;
    private final NotificationCenterService notificationCenter;
    private ScheduledExecutorService scheduler;

    public CalendarService() {
        this(new LocalCalendarStore(), NotificationCenterService.getInstance());
    }

    /**
     * Instância única do app: Calendário, Dashboard e o agendador de lembretes usam a mesma,
     * assim só existe um agendador rodando e nenhum lembrete dispara em duplicidade.
     */
    public static synchronized CalendarService getInstance() {
        if (instance == null) {
            instance = new CalendarService();
        }
        return instance;
    }

    public CalendarService(CalendarRepository repository, NotificationCenterService notificationCenter) {
        this.repository = repository;
        this.notificationCenter = notificationCenter;
    }

    // ==================== SCHEDULER DE LEMBRETES ====================

    public synchronized void startReminderScheduler() {
        if (scheduler != null && !scheduler.isShutdown()) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "canivete-calendar-reminders");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::checkAndTriggerDueReminders, 0, 15, TimeUnit.SECONDS);
    }

    public synchronized void stopReminderScheduler() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    public int checkAndTriggerDueReminders() {
        return checkAndTriggerDueReminders(LocalDateTime.now());
    }

    /** Sincronizado: o agendador e qualquer chamada manual nunca disparam o mesmo lembrete duas vezes. */
    synchronized int checkAndTriggerDueReminders(LocalDateTime referenceTime) {
        int triggeredCount = 0;
        try {
            List<Reminder> all = repository.findAllReminders();
            for (Reminder reminder : all) {
                if (!reminder.isDisparado() && !reminder.getHorarioDisparo().isAfter(referenceTime)) {
                    reminder.setDisparado(true);
                    repository.saveReminder(reminder);

                    notificationCenter.publish(
                            NotificationSource.CALENDAR_REMINDER,
                            reminder.getTitulo(),
                            "Compromisso agendado (" + reminder.getOffsetLabel() + ")",
                            reminder.getEventId(),
                            true
                    );
                    triggeredCount++;
                }
            }
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Não foi possível verificar os lembretes agora; tenta de novo no próximo ciclo", e);
        }
        return triggeredCount;
    }

    // ==================== EVENTOS & LEMBRETES ====================

    public CalendarEvent createOrUpdateEvent(
            String existingId,
            String titulo,
            String descricao,
            String local,
            String categoriaColor,
            LocalDateTime inicio,
            LocalDateTime fim,
            List<Integer> lembretesMinutosAntes
    ) throws IOException {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("O título do evento é obrigatório.");
        }
        if (inicio == null) {
            throw new IllegalArgumentException("A data e hora de início são obrigatórias.");
        }

        String id = (existingId == null || existingId.isBlank()) ? UUID.randomUUID().toString() : existingId;
        CalendarEvent event = new CalendarEvent(
                id,
                titulo.trim(),
                descricao,
                local,
                categoriaColor,
                inicio,
                fim,
                lembretesMinutosAntes
        );

        repository.saveEvent(event);
        syncRemindersForEvent(event);
        return event;
    }

    private void syncRemindersForEvent(CalendarEvent event) throws IOException {
        LocalDateTime now = LocalDateTime.now();
        List<Reminder> generated = new ArrayList<>();

        for (Integer minutesBefore : event.getLembretesMinutosAntes()) {
            if (minutesBefore == null || minutesBefore < 0) continue;
            LocalDateTime triggerAt = event.getInicio().minusMinutes(minutesBefore);
            // Se o horário do lembrete já passou antes mesmo de ser criado, marca como disparado
            boolean alreadyPast = triggerAt.isBefore(now.minusMinutes(1));
            generated.add(new Reminder(
                    UUID.randomUUID().toString(),
                    event.getId(),
                    event.getTitulo(),
                    triggerAt,
                    minutesBefore,
                    alreadyPast
            ));
        }

        repository.replaceRemindersForEvent(event.getId(), generated);
    }

    public void deleteEvent(String eventId) throws IOException {
        repository.deleteEventById(eventId);
        repository.deleteRemindersByEventId(eventId);
    }

    public List<CalendarEvent> getEventsForDate(LocalDate date) throws IOException {
        return repository.findAllEvents().stream()
                .filter(e -> !date.isBefore(e.getInicio().toLocalDate()) && !date.isAfter(e.getFim().toLocalDate()))
                .sorted(Comparator.comparing(CalendarEvent::getInicio))
                .toList();
    }

    public List<CalendarEvent> getEventsBetween(LocalDate startDate, LocalDate endDate) throws IOException {
        return repository.findAllEvents().stream()
                .filter(e -> !e.getFim().toLocalDate().isBefore(startDate) && !e.getInicio().toLocalDate().isAfter(endDate))
                .sorted(Comparator.comparing(CalendarEvent::getInicio))
                .toList();
    }

    public List<Reminder> getUpcomingReminders(int limit) throws IOException {
        LocalDateTime now = LocalDateTime.now();
        return repository.findAllReminders().stream()
                .filter(r -> !r.isDisparado() && !r.getHorarioDisparo().isBefore(now.minusMinutes(1)))
                .sorted(Comparator.comparing(Reminder::getHorarioDisparo))
                .limit(limit)
                .toList();
    }

    // ==================== TAREFAS (KANBAN) ====================

    public CalendarTask createOrUpdateTask(
            String existingId,
            String titulo,
            String descricao,
            CalendarTask.Status status,
            CalendarTask.Priority priority,
            LocalDate prazoData,
            java.time.LocalTime prazoHora
    ) throws IOException {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("O título da tarefa é obrigatório.");
        }

        String id = (existingId == null || existingId.isBlank()) ? UUID.randomUUID().toString() : existingId;
        CalendarTask task = new CalendarTask(
                id,
                titulo.trim(),
                descricao,
                status,
                priority,
                prazoData,
                prazoHora,
                LocalDateTime.now()
        );
        return repository.saveTask(task);
    }

    public void moveTaskStatus(CalendarTask task, CalendarTask.Status newStatus) throws IOException {
        task.setStatus(newStatus);
        repository.saveTask(task);
    }

    public void deleteTask(String taskId) throws IOException {
        repository.deleteTaskById(taskId);
    }

    public List<CalendarTask> getAllTasks() throws IOException {
        return repository.findAllTasks().stream()
                .sorted(Comparator
                        .comparing(CalendarTask::getPrazoData, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(t -> t.getPriority().ordinal(), Comparator.reverseOrder())
                        .thenComparing(CalendarTask::getTitulo, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public List<CalendarTask> getTasksForDate(LocalDate date) throws IOException {
        return repository.findAllTasks().stream()
                .filter(t -> date.equals(t.getPrazoData()))
                .sorted(Comparator.comparing(t -> t.getPriority().ordinal(), Comparator.reverseOrder()))
                .toList();
    }

    // ==================== AGENDA CRONOLÓGICA UNIFICADA ====================

    public List<AgendaItem> getChronologicalAgenda(LocalDate fromDate, boolean includeCompletedTasks) throws IOException {
        List<AgendaItem> items = new ArrayList<>();

        for (CalendarEvent event : repository.findAllEvents()) {
            if (!event.getFim().toLocalDate().isBefore(fromDate)) {
                items.add(AgendaItem.fromEvent(event));
            }
        }

        for (CalendarTask task : repository.findAllTasks()) {
            if (!includeCompletedTasks && task.getStatus() == CalendarTask.Status.DONE) {
                continue;
            }
            if (task.getPrazoData() == null || !task.getPrazoData().isBefore(fromDate) || task.getStatus() != CalendarTask.Status.DONE) {
                items.add(AgendaItem.fromTask(task));
            }
        }

        items.sort(Comparator.comparing(AgendaItem::sortKey));
        return items;
    }

    public static LocalDate startOfWeek(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static LocalDate startOfMonthGrid(YearMonth month) {
        return startOfWeek(month.atDay(1));
    }
}