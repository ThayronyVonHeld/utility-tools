package com.sgr.utilitytools_v1.clock.alarm;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Um alarme: horário, nome opcional, estado (ligado/desligado) e dias de repetição.
 * Sem dias de repetição ele toca uma vez e se desliga.
 */
public class Alarm {

    /** Ordem de exibição dos dias: Dom ... Sáb. */
    public static final List<DayOfWeek> WEEK_ORDER = List.of(
            DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    private static final Set<DayOfWeek> WEEKDAYS = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
    private static final Set<DayOfWeek> WEEKEND = EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);

    private final String id;
    private LocalTime time;
    private String label;
    private boolean enabled;
    private final EnumSet<DayOfWeek> repeatDays = EnumSet.noneOf(DayOfWeek.class);

    public Alarm(String id, LocalTime time, String label, boolean enabled, Collection<DayOfWeek> days) {
        this.id = Objects.requireNonNull(id);
        this.time = time.truncatedTo(ChronoUnit.MINUTES);
        this.label = label == null ? "" : label.trim();
        this.enabled = enabled;
        if (days != null) {
            this.repeatDays.addAll(days);
        }
    }

    public static Alarm create(LocalTime time, String label, Collection<DayOfWeek> days) {
        return new Alarm(UUID.randomUUID().toString(), time, label, true, days);
    }

    public String getId() { return id; }
    public LocalTime getTime() { return time; }
    public String getLabel() { return label; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Set<DayOfWeek> getRepeatDays() {
        return repeatDays.isEmpty() ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(repeatDays);
    }

    public boolean isRepeating() { return !repeatDays.isEmpty(); }

    public String displayName() {
        return label.isEmpty() ? "Alarme" : label;
    }

    /** O alarme deve tocar neste minuto? */
    public boolean ringsAt(LocalDateTime minute) {
        return enabled
                && minute.getHour() == time.getHour()
                && minute.getMinute() == time.getMinute()
                && (repeatDays.isEmpty() || repeatDays.contains(minute.getDayOfWeek()));
    }

    /** Próximo toque depois de {@code from}; vazio se o alarme estiver desligado. */
    public Optional<LocalDateTime> nextOccurrence(LocalDateTime from) {
        return enabled ? Optional.of(nextOccurrence(time, repeatDays, from)) : Optional.empty();
    }

    /** Próximo instante (estritamente depois de {@code from}) para um horário e dias de repetição. */
    public static LocalDateTime nextOccurrence(LocalTime time, Collection<DayOfWeek> days, LocalDateTime from) {
        for (int d = 0; d <= 7; d++) {
            var date = from.toLocalDate().plusDays(d);
            if (days.isEmpty() || days.contains(date.getDayOfWeek())) {
                LocalDateTime candidate = date.atTime(time);
                if (candidate.isAfter(from)) {
                    return candidate;
                }
            }
        }
        throw new IllegalStateException("Sem próxima ocorrência para " + time + " " + days);
    }

    // ---------- Textos ----------

    public static String dayLabel(DayOfWeek day) {
        return switch (day) {
            case SUNDAY -> "Dom";
            case MONDAY -> "Seg";
            case TUESDAY -> "Ter";
            case WEDNESDAY -> "Qua";
            case THURSDAY -> "Qui";
            case FRIDAY -> "Sex";
            case SATURDAY -> "Sáb";
        };
    }

    public String repeatSummary() {
        if (repeatDays.isEmpty()) return "Uma vez";
        if (repeatDays.size() == 7) return "Todos os dias";
        if (repeatDays.equals(WEEKDAYS)) return "Dias úteis";
        if (repeatDays.equals(WEEKEND)) return "Fins de semana";

        List<String> names = new ArrayList<>();
        for (DayOfWeek d : WEEK_ORDER) {
            if (repeatDays.contains(d)) names.add(dayLabel(d));
        }
        return String.join(", ", names);
    }

    /** Ex.: "5 min", "1 h 30 min", "1 d 2 h". Arredonda para cima; menos de 1 min vira "menos de 1 min". */
    public static String describeUntil(Duration duration) {
        long minutes = (duration.getSeconds() + 59) / 60;
        if (minutes <= 0) return "menos de 1 min";

        long days = minutes / 1440;
        long hours = (minutes % 1440) / 60;
        long mins = minutes % 60;

        List<String> parts = new ArrayList<>();
        if (days > 0) parts.add(days + " d");
        if (hours > 0) parts.add(hours + " h");
        if (mins > 0) parts.add(mins + " min");
        return String.join(" ", parts);
    }
}
