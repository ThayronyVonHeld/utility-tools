package com.sgr.utilitytools_v1.quicknotes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LocalQuickNotesStore implements QuickNotesRepository {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final Pattern OBJECT_PATTERN = Pattern.compile("\\{[^{}]*}");
    private static final Pattern FIELD_PATTERN = Pattern.compile(
            "\"([^\"]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"\\\\])*)\"|(true|false))"
    );

    private final Path baseDirectory;
    private final Path notesFile;

    public LocalQuickNotesStore() {
        this(defaultStoragePath());
    }

    public LocalQuickNotesStore(Path baseDirectory) {
        this.baseDirectory = baseDirectory;
        this.notesFile = baseDirectory.resolve("notes.json");
    }

    public static Path defaultStoragePath() {
        return Paths.get(System.getProperty("user.home"), ".utility-tools", "quicknotes");
    }

    private synchronized void ensureFile() throws IOException {
        Files.createDirectories(baseDirectory);
        if (Files.notExists(notesFile)) {
            writeAtomically("[]\n");
        }
    }

    @Override
    public synchronized List<QuickNote> findAll() throws IOException {
        ensureFile();
        String json = Files.readString(notesFile, StandardCharsets.UTF_8).trim();
        if (json.isEmpty() || "[]".equals(json)) {
            return new ArrayList<>();
        }

        List<QuickNote> list = new ArrayList<>();
        Matcher objMatcher = OBJECT_PATTERN.matcher(json);
        while (objMatcher.find()) {
            Map<String, String> fields = new LinkedHashMap<>();
            Matcher fieldMatcher = FIELD_PATTERN.matcher(objMatcher.group());
            while (fieldMatcher.find()) {
                String key = fieldMatcher.group(1);
                String strVal = fieldMatcher.group(2);
                String boolVal = fieldMatcher.group(3);
                fields.put(key, strVal != null ? unescape(strVal) : boolVal);
            }

            if (fields.containsKey("id") && fields.containsKey("titulo")) {
                list.add(new QuickNote(
                        fields.get("id"),
                        fields.get("titulo"),
                        fields.getOrDefault("conteudo", ""),
                        Boolean.parseBoolean(fields.getOrDefault("fixada", "false")),
                        LocalDateTime.parse(fields.get("criadaEm"), DT_FMT),
                        LocalDateTime.parse(fields.get("atualizadaEm"), DT_FMT)
                ));
            }
        }
        return list;
    }

    @Override
    public synchronized Optional<QuickNote> findById(String id) throws IOException {
        return findAll().stream()
                .filter(n -> n.getId().equals(id))
                .findFirst();
    }

    @Override
    public synchronized QuickNote save(QuickNote note) throws IOException {
        List<QuickNote> all = findAll();
        all.removeIf(existing -> existing.getId().equals(note.getId()));
        all.add(note);
        persistAll(all);
        return note;
    }

    @Override
    public synchronized boolean deleteById(String id) throws IOException {
        List<QuickNote> all = findAll();
        boolean removed = all.removeIf(n -> n.getId().equals(id));
        if (removed) {
            persistAll(all);
        }
        return removed;
    }

    private void persistAll(List<QuickNote> notes) throws IOException {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < notes.size(); i++) {
            QuickNote n = notes.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(escape(n.getId())).append("\",\n")
                    .append("    \"titulo\": \"").append(escape(n.getTitulo())).append("\",\n")
                    .append("    \"conteudo\": \"").append(escape(n.getConteudo())).append("\",\n")
                    .append("    \"fixada\": ").append(n.isFixada()).append(",\n")
                    .append("    \"criadaEm\": \"").append(n.getCriadaEm().format(DT_FMT)).append("\",\n")
                    .append("    \"atualizadaEm\": \"").append(n.getAtualizadaEm().format(DT_FMT)).append("\"\n")
                    .append("  }");
            if (i < notes.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");
        writeAtomically(sb.toString());
    }

    private void writeAtomically(String content) throws IOException {
        Files.createDirectories(baseDirectory);
        Path tmp = baseDirectory.resolve("notes.json.tmp");
        Files.writeString(tmp, content, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, notesFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            Files.move(tmp, notesFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String escape(String v) {
        if (v == null) return "";
        return v.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String unescape(String v) {
        return v.replace("\\t", "\t")
                .replace("\\r", "\r")
                .replace("\\n", "\n")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }
}