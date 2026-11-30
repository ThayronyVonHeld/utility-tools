package com.sgr.utilitytools_v1.dashboard;

import com.sgr.utilitytools_v1.calendar.AgendaItem;
import com.sgr.utilitytools_v1.calendar.CalendarService;
import com.sgr.utilitytools_v1.clock.alarm.Alarm;
import com.sgr.utilitytools_v1.clock.alarm.AlarmStore;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.AlarmsOverview;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.DashboardAlarmSummary;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.UpcomingAgendaCardItem;
import com.sgr.utilitytools_v1.quicknotes.QuickNote;
import com.sgr.utilitytools_v1.quicknotes.QuickNotesService;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DashboardService {

    @FunctionalInterface
    public interface AlarmSource {
        List<DashboardAlarmSummary> fetchAlarms();
    }

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final LocalDashboardStore dashboardStore;
    private final CalendarService calendarService;
    private final QuickNotesService quickNotesService;
    private AlarmSource alarmSource;

    public DashboardService() {
        this(
                new LocalDashboardStore(),
                new CalendarService(),
                new QuickNotesService(),
                DashboardService::readAlarmsFromAlarmStore
        );
    }

    public DashboardService(
            LocalDashboardStore dashboardStore,
            CalendarService calendarService,
            QuickNotesService quickNotesService,
            AlarmSource alarmSource
    ) {
        this.dashboardStore = dashboardStore;
        this.calendarService = calendarService;
        this.quickNotesService = quickNotesService;
        this.alarmSource = alarmSource != null ? alarmSource : List::of;
    }

    public void setAlarmSource(AlarmSource alarmSource) {
        this.alarmSource = alarmSource != null ? alarmSource : List::of;
    }

    public QuickNotesService getQuickNotesService() {
        return quickNotesService;
    }

    // ==================== 1. ATALHOS RÁPIDOS ====================

    public List<DashboardShortcut> getSelectedShortcuts() throws IOException {
        return dashboardStore.loadShortcuts();
    }

    public void updateSelectedShortcuts(List<DashboardShortcut> shortcuts) throws IOException {
        dashboardStore.saveShortcuts(shortcuts);
    }

    // ==================== 2. PRÓXIMOS EVENTOS (AGENDA) ====================

    public List<UpcomingAgendaCardItem> getUpcomingAgendaItems(int limit) throws IOException {
        return getUpcomingAgendaItems(limit, LocalDate.now());
    }

    List<UpcomingAgendaCardItem> getUpcomingAgendaItems(int limit, LocalDate referenceDate) throws IOException {
        List<AgendaItem> items = calendarService.getChronologicalAgenda(referenceDate, false);
        return items.stream()
                .limit(limit)
                .map(item -> UpcomingAgendaCardItem.fromAgendaItem(item, referenceDate))
                .toList();
    }

    // ==================== 3. ALARMES ATIVOS ====================

    public AlarmsOverview getAlarmsOverview(int limit) {
        List<DashboardAlarmSummary> all = new ArrayList<>(alarmSource.fetchAlarms());

        int activeCount = (int) all.stream()
                .filter(DashboardAlarmSummary::enabled)
                .count();

        // Prioriza alarmes ativados ordenados pelo próximo horário; completa com desativados se houver menos que `limit`
        List<DashboardAlarmSummary> sorted = all.stream()
                .sorted(Comparator
                        .comparing(DashboardAlarmSummary::enabled).reversed()
                        .thenComparing(DashboardAlarmSummary::time, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(limit)
                .toList();

        return new AlarmsOverview(activeCount, sorted);
    }

    // ==================== 4. NOTAS RÁPIDAS ====================

    public List<QuickNote> getRecentQuickNotes(int limit) throws IOException {
        return quickNotesService.getRecentNotes(limit);
    }

    // ==================== ADAPTADOR PARA O ALARMSTORE EXISTENTE ====================

    private static List<DashboardAlarmSummary> readAlarmsFromAlarmStore() {
        try {
            AlarmStore store = new AlarmStore(AlarmStore.defaultPath());
            Method loadMethod = null;
            for (String candidate : List.of("load", "loadAll", "findAll", "getAll")) {
                try {
                    loadMethod = AlarmStore.class.getMethod(candidate);
                    break;
                } catch (NoSuchMethodException ignored) {
                }
            }
            if (loadMethod == null) {
                return List.of();
            }
            Object raw = loadMethod.invoke(store);
            if (!(raw instanceof Collection<?> alarms)) {
                return List.of();
            }

            List<DashboardAlarmSummary> summaries = new ArrayList<>();
            for (Object item : alarms) {
                if (item instanceof Alarm alarm) {
                    summaries.add(mapAlarm(alarm));
                }
            }
            return summaries;
        } catch (Throwable ignored) {
            return List.of();
        }
    }

    private static DashboardAlarmSummary mapAlarm(Alarm alarm) {
        String id = invokeString(alarm, List.of("getId"), "");
        LocalTime time = invokeTime(alarm, List.of("getTime", "getAlarmTime", "getHorario"));
        boolean enabled = invokeBoolean(alarm, List.of("isEnabled", "isActive", "isAtivo"), true);
        String recurrence = extractRecurrenceLabel(alarm);

        String formattedTime = time != null ? time.format(TIME_FMT) : "--:--";
        return new DashboardAlarmSummary(id, time, formattedTime, recurrence, enabled);
    }

    private static String extractRecurrenceLabel(Alarm alarm) {
        try {
            for (String methodName : List.of("getDaysOfWeek", "getRepeatDays", "getDays", "getDias")) {
                try {
                    Method m = alarm.getClass().getMethod(methodName);
                    Object result = m.invoke(alarm);
                    if (result instanceof Set<?> days) {
                        if (days.isEmpty()) return "Uma vez";
                        if (days.size() == 7) return "Todos os dias";
                        if (days.size() == 5
                                && days.contains(DayOfWeek.MONDAY)
                                && days.contains(DayOfWeek.TUESDAY)
                                && days.contains(DayOfWeek.WEDNESDAY)
                                && days.contains(DayOfWeek.THURSDAY)
                                && days.contains(DayOfWeek.FRIDAY)) {
                            return "Segunda a sexta";
                        }
                        return days.stream()
                                .filter(DayOfWeek.class::isInstance)
                                .map(DayOfWeek.class::cast)
                                .sorted()
                                .map(d -> d.getDisplayName(TextStyle.SHORT, PT_BR).replace(".", ""))
                                .reduce((a, b) -> a + ", " + b)
                                .orElse("Personalizado");
                    }
                } catch (NoSuchMethodException ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        String label = invokeString(alarm, List.of("getLabel", "getName", "getDescricao"), "");
        return label.isBlank() ? "Todos os dias" : label;
    }

    private static String invokeString(Object target, List<String> names, String fallback) {
        for (String name : names) {
            try {
                Method m = target.getClass().getMethod(name);
                Object v = m.invoke(target);
                if (v != null) return v.toString();
            } catch (Throwable ignored) {
            }
        }
        return fallback;
    }

    private static LocalTime invokeTime(Object target, List<String> names) {
        for (String name : names) {
            try {
                Method m = target.getClass().getMethod(name);
                Object v = m.invoke(target);
                if (v instanceof LocalTime lt) return lt;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean invokeBoolean(Object target, List<String> names, boolean fallback) {
        for (String name : names) {
            try {
                Method m = target.getClass().getMethod(name);
                Object v = m.invoke(target);
                if (v instanceof Boolean b) return b;
            } catch (Throwable ignored) {
            }
        }
        return fallback;
    }
}