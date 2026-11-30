package com.sgr.utilitytools_v1.quicknotes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class QuickNote {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private String id;
    private String titulo;
    private String conteudo;
    private boolean fixada;
    private LocalDateTime criadaEm;
    private LocalDateTime atualizadaEm;

    public QuickNote() {
    }

    public QuickNote(
            String id,
            String titulo,
            String conteudo,
            boolean fixada,
            LocalDateTime criadaEm,
            LocalDateTime atualizadaEm
    ) {
        this.id = Objects.requireNonNull(id, "id não pode ser nulo");
        this.titulo = Objects.requireNonNull(titulo, "titulo não pode ser nulo");
        this.conteudo = conteudo != null ? conteudo : "";
        this.fixada = fixada;
        this.criadaEm = criadaEm != null ? criadaEm : LocalDateTime.now();
        this.atualizadaEm = atualizadaEm != null ? atualizadaEm : this.criadaEm;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getConteudo() {
        return conteudo;
    }

    public void setConteudo(String conteudo) {
        this.conteudo = conteudo;
    }

    public boolean isFixada() {
        return fixada;
    }

    public void setFixada(boolean fixada) {
        this.fixada = fixada;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }

    public void setCriadaEm(LocalDateTime criadaEm) {
        this.criadaEm = criadaEm;
    }

    public LocalDateTime getAtualizadaEm() {
        return atualizadaEm;
    }

    public void setAtualizadaEm(LocalDateTime atualizadaEm) {
        this.atualizadaEm = atualizadaEm;
    }

    public String getRelativeUpdatedLabel() {
        return getRelativeUpdatedLabel(LocalDate.now());
    }

    public String getRelativeUpdatedLabel(LocalDate today) {
        if (atualizadaEm == null) {
            return "";
        }
        LocalDate noteDate = atualizadaEm.toLocalDate();
        if (noteDate.equals(today)) {
            return "Atualizada hoje às " + atualizadaEm.format(TIME_FMT);
        }
        if (noteDate.equals(today.minusDays(1))) {
            return "Atualizada ontem às " + atualizadaEm.format(TIME_FMT);
        }
        return "Atualizada em " + atualizadaEm.format(DATE_TIME_FMT);
    }

    public String getSnippet(int maxChars) {
        if (conteudo == null || conteudo.isBlank()) {
            return "Sem conteúdo adicional.";
        }
        String singleLine = conteudo.replaceAll("\\s+", " ").trim();
        if (singleLine.length() <= maxChars) {
            return singleLine;
        }
        return singleLine.substring(0, maxChars).trim() + "...";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QuickNote that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}