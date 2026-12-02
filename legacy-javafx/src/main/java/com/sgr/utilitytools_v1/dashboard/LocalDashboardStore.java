package com.sgr.utilitytools_v1.dashboard;

import com.sgr.utilitytools_v1.util.AppPaths;
import com.sgr.utilitytools_v1.util.AtomicFiles;
import com.sgr.utilitytools_v1.util.Json;
import com.sgr.utilitytools_v1.util.JsonFiles;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Persiste a ordem e a seleção personalizada dos atalhos rápidos do Dashboard
 * ({@code shortcuts.json}: lista de nomes de {@link DashboardShortcut}).
 */
public class LocalDashboardStore {

    private static final System.Logger LOG = System.getLogger(LocalDashboardStore.class.getName());

    private final Path shortcutsFile;

    public LocalDashboardStore() {
        this(defaultStoragePath());
    }

    public LocalDashboardStore(Path baseDirectory) {
        this.shortcutsFile = baseDirectory.resolve("shortcuts.json");
    }

    public static Path defaultStoragePath() {
        return AppPaths.resolve("dashboard");
    }

    public synchronized List<DashboardShortcut> loadShortcuts() throws IOException {
        if (Files.notExists(shortcutsFile)) {
            List<DashboardShortcut> defaults = DashboardShortcut.defaultShortcuts();
            saveShortcuts(defaults);
            return new ArrayList<>(defaults);
        }

        String content = Files.readString(shortcutsFile, StandardCharsets.UTF_8);
        if (content.isBlank()) {
            return new ArrayList<>(DashboardShortcut.defaultShortcuts());
        }

        Object root;
        try {
            root = Json.parse(content);
            if (!(root instanceof List<?>)) {
                throw new Json.JsonException("esperava uma lista de nomes");
            }
        } catch (Json.JsonException e) {
            JsonFiles.preserveCorrupted(shortcutsFile, e.getMessage());
            return new ArrayList<>(DashboardShortcut.defaultShortcuts());
        }

        List<DashboardShortcut> loaded = new ArrayList<>();
        for (Object item : (List<?>) root) {
            try {
                DashboardShortcut sc = DashboardShortcut.valueOf(String.valueOf(item));
                if (!loaded.contains(sc)) {
                    loaded.add(sc);
                }
            } catch (IllegalArgumentException unknownShortcut) {
                // Atalho removido/renomeado em versões novas: segue sem ele, mas deixa rastro no log.
                LOG.log(System.Logger.Level.WARNING, "Atalho desconhecido ignorado: " + item);
            }
        }
        return loaded;
    }

    public synchronized void saveShortcuts(List<DashboardShortcut> shortcuts) throws IOException {
        List<String> names = shortcuts.stream().map(DashboardShortcut::name).toList();
        AtomicFiles.writeString(shortcutsFile, Json.stringifyPretty(names));
    }
}
