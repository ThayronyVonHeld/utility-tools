package com.sgr.utilitytools_v1.quicknotes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Nota rápida. Imutável: para alterar use {@link #edited}, que devolve uma nova instância
 * (assim o objeto lido do repositório nunca é modificado "por fora").
 */
public final class QuickNote {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final String id;
    private final String title;
    private final String content;
    private final boolean pinned;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public QuickNote(
            String id,
            String title,
            String content,
            boolean pinned,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id não pode ser nulo");
        this.title = Objects.requireNonNull(title, "title não pode ser nulo");
        this.content = content != null ? content : "";
        this.pinned = pinned;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
    }

    /** Nova versão desta nota (mesmo id e data de criação) com os campos editados. */
    public QuickNote edited(String newTitle, String newContent, boolean newPinned, LocalDateTime now) {
        return new QuickNote(id, newTitle, newContent, newPinned, createdAt, now);
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public boolean isPinned() {
        return pinned;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getRelativeUpdatedLabel() {
        return getRelativeUpdatedLabel(LocalDate.now());
    }

    public String getRelativeUpdatedLabel(LocalDate today) {
        LocalDate noteDate = updatedAt.toLocalDate();
        if (noteDate.equals(today)) {
            return "Atualizada hoje às " + updatedAt.format(TIME_FMT);
        }
        if (noteDate.equals(today.minusDays(1))) {
            return "Atualizada ontem às " + updatedAt.format(TIME_FMT);
        }
        return "Atualizada em " + updatedAt.format(DATE_TIME_FMT);
    }

    public String getSnippet(int maxChars) {
        if (content.isBlank()) {
            return "Sem conteúdo adicional.";
        }
        String singleLine = content.replaceAll("\\s+", " ").trim();
        if (singleLine.length() <= maxChars) {
            return singleLine;
        }
        return singleLine.substring(0, maxChars).trim() + "...";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QuickNote that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
