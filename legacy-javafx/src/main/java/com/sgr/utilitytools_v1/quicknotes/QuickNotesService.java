package com.sgr.utilitytools_v1.quicknotes;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

public class QuickNotesService {

    private static QuickNotesService instance;

    private final QuickNotesRepository repository;
    private final Supplier<LocalDateTime> clock;

    public QuickNotesService() {
        this(new LocalQuickNotesStore());
    }

    public QuickNotesService(QuickNotesRepository repository) {
        this(repository, LocalDateTime::now);
    }

    /** Construtor para testes: permite injetar o relógio. */
    QuickNotesService(QuickNotesRepository repository, Supplier<LocalDateTime> clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Instância compartilhada (Dashboard e demais telas enxergam as mesmas notas). */
    public static synchronized QuickNotesService getInstance() {
        if (instance == null) {
            instance = new QuickNotesService();
        }
        return instance;
    }

    public QuickNote createOrUpdate(String existingId, String title, String content, boolean pinned) throws IOException {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("O título da nota é obrigatório.");
        }

        String cleanTitle = title.trim();
        String cleanContent = content != null ? content.trim() : "";
        LocalDateTime now = clock.get();

        if (existingId != null && !existingId.isBlank()) {
            QuickNote existing = repository.findById(existingId).orElse(null);
            if (existing != null) {
                return repository.save(existing.edited(cleanTitle, cleanContent, pinned, now));
            }
        }

        return repository.save(new QuickNote(
                UUID.randomUUID().toString(), cleanTitle, cleanContent, pinned, now, now));
    }

    public List<QuickNote> listAllSorted() throws IOException {
        return repository.findAll().stream()
                .sorted(Comparator
                        .comparing(QuickNote::isPinned).reversed()
                        .thenComparing(QuickNote::getUpdatedAt, Comparator.reverseOrder()))
                .toList();
    }

    public List<QuickNote> getRecentNotes(int limit) throws IOException {
        return listAllSorted().stream()
                .limit(limit)
                .toList();
    }

    public List<QuickNote> search(String query) throws IOException {
        if (query == null || query.isBlank()) {
            return listAllSorted();
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        return listAllSorted().stream()
                .filter(n -> n.getTitle().toLowerCase(Locale.ROOT).contains(q)
                        || n.getContent().toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    public void deleteNote(String id) throws IOException {
        repository.deleteById(id);
    }
}
