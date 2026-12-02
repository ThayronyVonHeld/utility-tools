package com.sgr.utilitytools_v1.dashboard;

import com.sgr.utilitytools_v1.calendar.AgendaItem;
import com.sgr.utilitytools_v1.calendar.CalendarService;
import com.sgr.utilitytools_v1.clock.alarm.Alarm;
import com.sgr.utilitytools_v1.clock.alarm.AlarmService;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.AlarmsOverview;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.DashboardAlarmSummary;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.UpcomingAgendaCardItem;
import com.sgr.utilitytools_v1.quicknotes.QuickNote;
import com.sgr.utilitytools_v1.quicknotes.QuickNotesService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class DashboardService {

    @FunctionalInterface
    public interface AlarmSource {
        List<DashboardAlarmSummary> fetchAlarms();
    }

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static DashboardService instance;

    private final LocalDashboardStore dashboardStore;
    private final CalendarService calendarService;
    private final QuickNotesService quickNotesService;
    private AlarmSource alarmSource;

    public DashboardService() {
        this(
                new LocalDashboardStore(),
                CalendarService.getInstance(),
                QuickNotesService.getInstance(),
                DashboardService::alarmsFromAlarmService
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

    /** Instância compartilhada: reabrir o Dashboard não recria serviços nem stores. */
    public static synchronized DashboardService getInstance() {
        if (instance == null) {
            instance = new DashboardService();
        }
        return instance;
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

    // ==================== ALARMES: CHAMADA DIRETA AO AlarmService ====================

    private static List<DashboardAlarmSummary> alarmsFromAlarmService() {
        return AlarmService.getInstance().getAlarms().stream()
                .map(DashboardService::summarize)
                .toList();
    }

    /** Converte um {@link Alarm} no resumo exibido no card (chamada direta: se a API mudar, o compilador avisa). */
    static DashboardAlarmSummary summarize(Alarm alarm) {
        return new DashboardAlarmSummary(
                alarm.getId(),
                alarm.getTime(),
                alarm.getTime().format(TIME_FMT),
                alarm.repeatSummary(),
                alarm.isEnabled());
    }
}
