package com.sgr.utilitytools_v1.clock.alarm;

import com.sgr.utilitytools_v1.util.AppPaths;
import com.sgr.utilitytools_v1.util.AtomicFiles;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Persistência dos alarmes em arquivo de texto (uma linha por alarme, campos separados por TAB):
 * id, HH:mm, ligado, dias (SUNDAY,MONDAY...), nome em base64.
 * Linhas inválidas são ignoradas para um arquivo ruim não impedir o app de abrir.
 */
public final class AlarmStore {

    private static final System.Logger LOG = System.getLogger(AlarmStore.class.getName());

    private final Path file;

    public AlarmStore(Path file) {
        this.file = file;
    }

    public static Path defaultPath() {
        return AppPaths.resolve("alarms.tsv");
    }

    public List<Alarm> load() throws IOException {
        List<Alarm> alarms = new ArrayList<>();
        if (!Files.exists(file)) {
            return alarms;
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            try {
                alarms.add(parse(line));
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Linha de alarme ignorada: " + line, e);
            }
        }
        return alarms;
    }

    public void save(List<Alarm> alarms) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (Alarm a : alarms) {
            sb.append(format(a)).append('\n');
        }

        AtomicFiles.writeString(file, sb.toString());
    }

    private static String format(Alarm a) {
        List<String> days = new ArrayList<>();
        for (DayOfWeek d : Alarm.WEEK_ORDER) {
            if (a.getRepeatDays().contains(d)) days.add(d.name());
        }
        return String.join("\t",
                a.getId(),
                a.getTime().toString(),
                String.valueOf(a.isEnabled()),
                String.join(",", days),
                Base64.getEncoder().encodeToString(a.getLabel().getBytes(StandardCharsets.UTF_8)));
    }

    private static Alarm parse(String line) {
        String[] f = line.split("\t", -1);
        if (f.length != 5) {
            throw new IllegalArgumentException("número de campos inválido: " + f.length);
        }
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        if (!f[3].isBlank()) {
            for (String d : f[3].split(",")) {
                days.add(DayOfWeek.valueOf(d.trim()));
            }
        }
        return new Alarm(
                f[0],
                LocalTime.parse(f[1]),
                new String(Base64.getDecoder().decode(f[4]), StandardCharsets.UTF_8),
                Boolean.parseBoolean(f[2]),
                days);
    }
}
