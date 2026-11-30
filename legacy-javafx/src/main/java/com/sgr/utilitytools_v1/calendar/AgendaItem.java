package com.sgr.utilitytools_v1.calendar;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Projeção cronológica unificada utilizada na visão "Agenda",
 * combinando Eventos e Tarefas.
 */
public record AgendaItem(
        Kind kind,
        LocalDate date,
        LocalTime time,
        LocalDateTime sortKey,
        String title,
        String subtitle,
        String badgeText,
        String accentColor,
        boolean completed,
        CalendarEvent event,
        CalendarTask task
) {
    public enum Kind {
        EVENT,
        TASK
    }

    public static AgendaItem fromEvent(CalendarEvent event) {
        String sub = event.getFormattedTimeRange();
        if (!event.getLocal().isBlank()) {
            sub += " • " + event.getLocal();
        }
        return new AgendaItem(
                Kind.EVENT,
                event.getInicio().toLocalDate(),
                event.getInicio().toLocalTime(),
                event.getInicio(),
                event.getTitulo(),
                sub,
                "EVENTO",
                event.getCategoriaColor(),
                false,
                event,
                null
        );
    }

    public static AgendaItem fromTask(CalendarTask task) {
        LocalDate d = task.getPrazoData();
        LocalTime t = task.getPrazoHora();
        LocalDateTime sort = d != null
                ? d.atTime(t != null ? t : LocalTime.MAX)
                : LocalDateTime.MAX;

        String sub = task.hasDeadline()
                ? "Prazo: " + task.getFormattedDeadline() + " • " + task.getStatus().getLabel()
                : "Sem prazo definido • " + task.getStatus().getLabel();

        return new AgendaItem(
                Kind.TASK,
                d,
                t,
                sort,
                task.getTitulo(),
                sub,
                "TAREFA • " + task.getPriority().getLabel().toUpperCase(),
                task.getPriority().getColor(),
                task.getStatus() == CalendarTask.Status.DONE,
                null,
                task
        );
    }
}