package com.sgr.utilitytools_v1.calendar;

import java.io.IOException;
import java.util.List;

/**
 * Contrato de persistência para Eventos, Tarefas e Lembretes.
 * Implementado localmente via LocalCalendarStore e preparado para migração futura ao MongoDB.
 */
public interface CalendarRepository {

    List<CalendarEvent> findAllEvents() throws IOException;

    CalendarEvent saveEvent(CalendarEvent event) throws IOException;

    boolean deleteEventById(String id) throws IOException;

    List<CalendarTask> findAllTasks() throws IOException;

    CalendarTask saveTask(CalendarTask task) throws IOException;

    boolean deleteTaskById(String id) throws IOException;

    List<Reminder> findAllReminders() throws IOException;

    void replaceRemindersForEvent(String eventId, List<Reminder> reminders) throws IOException;

    void saveReminder(Reminder reminder) throws IOException;

    void deleteRemindersByEventId(String eventId) throws IOException;
}