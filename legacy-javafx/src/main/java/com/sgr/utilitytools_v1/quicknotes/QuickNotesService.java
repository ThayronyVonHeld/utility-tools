package com.sgr.utilitytools_v1.quicknotes;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class QuickNotesService {

    private final QuickNotesRepository repository;

    public QuickNotesService() {
        this(new LocalQuickNotesStore());
    }

    public QuickNotesService(QuickNotesRepository repository) {
        this.repository = repository;
    }

    public QuickNote createOrUpdate(String existingId, String titulo, String conteudo, boolean fixada) throws IOException {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("O título da nota é obrigatório.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (existingId != null && !existingId.isBlank()) {
            QuickNote existing = repository.findById(existingId).orElse(null);
            if (existing != null) {
                existing.setTitulo(titulo.trim());
                existing.setConteudo(conteudo != null ? conteudo.trim() : "");
                existing.setFixada(fixada);
                existing.setAtualizadaEm(now);
                return repository.save(existing);
            }
        }

        QuickNote created = new QuickNote(
                UUID.randomUUID().toString(),
                titulo.trim(),
                conteudo != null ? conteudo.trim() : "",
                fixada,
                now,
                now
        );
        return repository.save(created);
    }

    public List<QuickNote> listAllSorted() throws IOException {
        return repository.findAll().stream()
                .sorted(Comparator
                        .comparing(QuickNote::isFixada).reversed()
                        .thenComparing(QuickNote::getAtualizadaEm, Comparator.reverseOrder()))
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
                .filter(n -> n.getTitulo().toLowerCase(Locale.ROOT).contains(q)
                        || n.getConteudo().toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    public void deleteNote(String id) throws IOException {
        repository.deleteById(id);
    }
}