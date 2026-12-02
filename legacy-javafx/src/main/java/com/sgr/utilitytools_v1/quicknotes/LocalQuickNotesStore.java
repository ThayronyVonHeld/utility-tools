package com.sgr.utilitytools_v1.quicknotes;

import com.sgr.utilitytools_v1.util.AppPaths;
import com.sgr.utilitytools_v1.util.Json;
import com.sgr.utilitytools_v1.util.JsonFiles;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Notas rápidas em {@code notes.json}. O JSON é lido por um parser de verdade, então chaves, aspas e barras
 * invertidas no texto da nota ({@code ${HOME}}, {@code C:\temp}) são preservadas.
 *
 * <p>Compatível com arquivos antigos (campos {@code titulo}, {@code conteudo}, {@code fixada},
 * {@code criadaEm}, {@code atualizadaEm}); a gravação usa os nomes em inglês.
 */
public class LocalQuickNotesStore implements QuickNotesRepository {

    private static final System.Logger LOG = System.getLogger(LocalQuickNotesStore.class.getName());

    private final Path notesFile;

    public LocalQuickNotesStore() {
        this(defaultStoragePath());
    }

    public LocalQuickNotesStore(Path baseDirectory) {
        this.notesFile = baseDirectory.resolve("notes.json");
    }

    public static Path defaultStoragePath() {
        return AppPaths.resolve("quicknotes");
    }

    @Override
    public synchronized List<QuickNote> findAll() throws IOException {
        List<QuickNote> list = new ArrayList<>();
        for (Map<String, Object> f : JsonFiles.readObjects(notesFile)) {
            try {
                list.add(fromJson(f));
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Nota ignorada por estar incompleta ou inválida: " + f, e);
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
        List<Map<String, Object>> objects = new ArrayList<>();
        for (QuickNote n : notes) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", n.getId());
            o.put("title", n.getTitle());
            o.put("content", n.getContent());
            o.put("pinned", n.isPinned());
            o.put("createdAt", n.getCreatedAt().toString());
            o.put("updatedAt", n.getUpdatedAt().toString());
            objects.add(o);
        }
        JsonFiles.writeObjects(notesFile, objects);
    }

    private static QuickNote fromJson(Map<String, Object> f) {
        String id = Json.string(f, "id", null);
        String title = firstPresent(f, "title", "titulo");
        if (id == null || title == null) {
            throw new IllegalArgumentException("id e título são obrigatórios");
        }
        String created = firstPresent(f, "createdAt", "criadaEm");
        String updated = firstPresent(f, "updatedAt", "atualizadaEm");
        LocalDateTime createdAt = created != null ? LocalDateTime.parse(created) : null;
        LocalDateTime updatedAt = updated != null ? LocalDateTime.parse(updated) : null;

        String pinnedKey = f.containsKey("pinned") ? "pinned" : "fixada";
        return new QuickNote(
                id,
                title,
                firstPresent(f, "content", "conteudo") != null ? firstPresent(f, "content", "conteudo") : "",
                Json.bool(f, pinnedKey, false),
                createdAt,
                updatedAt
        );
    }

    private static String firstPresent(Map<String, Object> f, String key, String legacyKey) {
        String v = Json.string(f, key, null);
        return v != null ? v : Json.string(f, legacyKey, null);
    }
}
