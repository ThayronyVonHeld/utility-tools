package com.sgr.utilitytools_v1.dashboard;

import com.sgr.utilitytools_v1.clock.alarm.Alarm;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.AlarmsOverview;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.DashboardAlarmSummary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DashboardServiceTest {

    @TempDir
    Path dir;

    @Test
    void summarizeReadsTheRealAlarmApi() {
        Alarm alarm = new Alarm("id-1", LocalTime.of(6, 5), "Acordar", true,
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY));

        DashboardAlarmSummary summary = DashboardService.summarize(alarm);

        assertEquals("id-1", summary.id());
        assertEquals(LocalTime.of(6, 5), summary.time());
        assertEquals("06:05", summary.formattedTime());
        assertEquals("Dias úteis", summary.recurrenceLabel());
        assertTrue(summary.enabled());
    }

    @Test
    void overviewCountsActiveAndListsActiveFirstByTime() {
        List<DashboardAlarmSummary> source = List.of(
                new DashboardAlarmSummary("a", LocalTime.of(9, 0), "09:00", "Uma vez", true),
                new DashboardAlarmSummary("b", LocalTime.of(7, 0), "07:00", "Uma vez", false),
                new DashboardAlarmSummary("c", LocalTime.of(6, 0), "06:00", "Uma vez", true));
        DashboardService service = new DashboardService(new LocalDashboardStore(dir), null, null, () -> source);

        AlarmsOverview overview = service.getAlarmsOverview(2);

        assertEquals(2, overview.activeCount());
        assertEquals(List.of("c", "a"), overview.nextAlarms().stream().map(DashboardAlarmSummary::id).toList());
    }
}
