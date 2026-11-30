package com.sgr.utilitytools_v1.dashboard;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Persiste a ordem e a seleção personalizada dos atalhos rápidos do Dashboard.
 */
public class LocalDashboardStore {

    private static final Pattern STRING_TOKEN = Pattern.compile("\"([A-Z0-9_]+)\"");

    private final Path baseDirectory;
    private final Path shortcutsFile;

    public LocalDashboardStore() {
        this(defaultStoragePath());
    }

    public LocalDashboardStore(Path baseDirectory) {
        this.baseDirectory = baseDirectory;
        this.shortcutsFile = baseDirectory.resolve("shortcuts.json");
    }

    public static Path defaultStoragePath() {
        return Paths.get(System.getProperty("user.home"), ".utility-tools", "dashboard");
    }

    public synchronized List<DashboardShortcut> loadShortcuts() throws IOException {
        Files.createDirectories(baseDirectory);
        if (Files.notExists(shortcutsFile)) {
            List<DashboardShortcut> defaults = DashboardShortcut.defaultShortcuts();
            saveShortcuts(defaults);
            return new ArrayList<>(defaults);
        }

        String content = Files.readString(shortcutsFile, StandardCharsets.UTF_8).trim();
        if (content.isEmpty()) {
            return new ArrayList<>(DashboardShortcut.defaultShortcuts());
        }

        List<DashboardShortcut> loaded = new ArrayList<>();
        Matcher matcher = STRING_TOKEN.matcher(content);
        while (matcher.find()) {
            try {
                DashboardShortcut sc = DashboardShortcut.valueOf(matcher.group(1));
                if (!loaded.contains(sc)) {
                    loaded.add(sc);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
        return loaded;
    }

    public synchronized void saveShortcuts(List<DashboardShortcut> shortcuts) throws IOException {
        Files.createDirectories(baseDirectory);
        String jsonArray = shortcuts.stream()
                .map(s -> "  \"" + s.name() + "\"")
                .collect(Collectors.joining(",\n", "[\n", "\n]\n"));

        Path tmp = baseDirectory.resolve("shortcuts.json.tmp");
        Files.writeString(tmp, jsonArray, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, shortcutsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            Files.move(tmp, shortcutsFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}