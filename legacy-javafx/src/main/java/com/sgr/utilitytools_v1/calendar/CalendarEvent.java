package com.sgr.utilitytools_v1.calendar;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class CalendarEvent {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private String id;
    private String titulo;
    private String descricao;
    private String local;
    private String categoriaColor;
    private LocalDateTime inicio;
    private LocalDateTime fim;
    private List<Integer> lembretesMinutosAntes;

    public CalendarEvent() {
        this.lembretesMinutosAntes = new ArrayList<>();
        this.categoriaColor = "#2563EB";
    }

    public CalendarEvent(
            String id,
            String titulo,
            String descricao,
            String local,
            String categoriaColor,
            LocalDateTime inicio,
            LocalDateTime fim,
            List<Integer> lembretesMinutosAntes
    ) {
        this.id = Objects.requireNonNull(id, "id não pode ser nulo");
        this.titulo = Objects.requireNonNull(titulo, "titulo não pode ser nulo");
        this.descricao = descricao != null ? descricao : "";
        this.local = local != null ? local : "";
        this.categoriaColor = (categoriaColor != null && !categoriaColor.isBlank()) ? categoriaColor : "#2563EB";
        this.inicio = Objects.requireNonNull(inicio, "inicio não pode ser nulo");
        this.fim = fim != null && !fim.isBefore(inicio) ? fim : inicio.plusHours(1);
        this.lembretesMinutosAntes = lembretesMinutosAntes != null
                ? new ArrayList<>(lembretesMinutosAntes)
                : new ArrayList<>();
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

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getLocal() {
        return local;
    }

    public void setLocal(String local) {
        this.local = local;
    }

    public String getCategoriaColor() {
        return categoriaColor;
    }

    public void setCategoriaColor(String categoriaColor) {
        this.categoriaColor = categoriaColor;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public void setInicio(LocalDateTime inicio) {
        this.inicio = inicio;
    }

    public LocalDateTime getFim() {
        return fim;
    }

    public void setFim(LocalDateTime fim) {
        this.fim = fim;
    }

    public List<Integer> getLembretesMinutosAntes() {
        return Collections.unmodifiableList(lembretesMinutosAntes);
    }

    public void setLembretesMinutosAntes(List<Integer> lembretesMinutosAntes) {
        this.lembretesMinutosAntes = lembretesMinutosAntes != null
                ? new ArrayList<>(lembretesMinutosAntes)
                : new ArrayList<>();
    }

    public String getFormattedTimeRange() {
        return inicio.format(TIME_FMT) + " - " + fim.format(TIME_FMT);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CalendarEvent that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}