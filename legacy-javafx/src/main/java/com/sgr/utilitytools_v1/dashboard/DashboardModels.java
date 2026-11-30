package com.sgr.utilitytools_v1.dashboard;

import com.sgr.utilitytools_v1.calendar.AgendaItem;
import com.sgr.utilitytools_v1.calendar.CalendarEvent;
import com.sgr.utilitytools_v1.calendar.CalendarTask;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

public final class DashboardModels {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter SHORT_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM");

    private DashboardModels() {
    }

    /**
     * Item formatado para o card "Próximos eventos" no Dashboard.
     */
    public record UpcomingAgendaCardItem(
            String dayNumber,
            String monthShort,
            String title,
            String whenLabel,
            String typeLabel,
            boolean isEvent,
            CalendarEvent event,
            CalendarTask task
    ) {
        public static UpcomingAgendaCardItem fromAgendaItem(AgendaItem item, LocalDate today) {
            LocalDate date = item.date();
            String dayStr = date != null ? String.format("%02d", date.getDayOfMonth()) : "—";
            String monthStr = date != null
                    ? date.getMonth().getDisplayName(TextStyle.SHORT, PT_BR)
                    .replace(".", "")
                    .toUpperCase(PT_BR)
                    : "SEM";

            String relativeDay;
            if (date == null) {
                relativeDay = "Sem prazo";
            } else if (date.isBefore(today)) {
                relativeDay = "Em atraso (" + date.format(SHORT_DATE_FMT) + ")";
            } else if (date.equals(today)) {
                relativeDay = "Hoje";
            } else if (date.equals(today.plusDays(1))) {
                relativeDay = "Amanhã";
            } else {
                String dow = date.getDayOfWeek().getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "");
                relativeDay = dow.substring(0, 1).toUpperCase(PT_BR) + dow.substring(1)
                        + ", " + date.format(SHORT_DATE_FMT);
            }

            String when = item.time() != null
                    ? relativeDay + " · " + item.time().format(TIME_FMT)
                    : relativeDay;

            boolean isEvent = item.kind() == AgendaItem.Kind.EVENT;
            return new UpcomingAgendaCardItem(
                    dayStr,
                    monthStr,
                    item.title(),
                    when,
                    isEvent ? "Evento" : "Tarefa",
                    isEvent,
                    item.event(),
                    item.task()
            );
        }
    }

    /**
     * Resumo de um alarme para o card "Alarmes ativos".
     */
    public record DashboardAlarmSummary(
            String id,
            LocalTime time,
            String formattedTime,
            String recurrenceLabel,
            boolean enabled
    ) {
        public String getStatusText() {
            return enabled ? "Ativado" : "Desativado";
        }
    }

    /**
     * Snapshot consolidado dos alarmes para o card do Dashboard.
     */
    public record AlarmsOverview(
            int activeCount,
            List<DashboardAlarmSummary> nextAlarms
    ) {
        public String getActiveCounterBadge() {
            if (activeCount == 0) return "Nenhum ativo";
            if (activeCount == 1) return "1 ativo";
            return activeCount + " ativos";
        }
    }
}