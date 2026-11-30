package com.sgr.utilitytools_v1.calendar;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class Reminder {

    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private String id;
    private String eventId;
    private String titulo;
    private LocalDateTime horarioDisparo;
    private int minutosAntecedencia;
    private boolean disparado;

    public Reminder() {
    }

    public Reminder(
            String id,
            String eventId,
            String titulo,
            LocalDateTime horarioDisparo,
            int minutosAntecedencia,
            boolean disparado
    ) {
        this.id = Objects.requireNonNull(id, "id não pode ser nulo");
        this.eventId = Objects.requireNonNull(eventId, "eventId não pode ser nulo");
        this.titulo = Objects.requireNonNull(titulo, "titulo não pode ser nulo");
        this.horarioDisparo = Objects.requireNonNull(horarioDisparo, "horarioDisparo não pode ser nulo");
        this.minutosAntecedencia = minutosAntecedencia;
        this.disparado = disparado;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public LocalDateTime getHorarioDisparo() {
        return horarioDisparo;
    }

    public void setHorarioDisparo(LocalDateTime horarioDisparo) {
        this.horarioDisparo = horarioDisparo;
    }

    public int getMinutosAntecedencia() {
        return minutosAntecedencia;
    }

    public void setMinutosAntecedencia(int minutosAntecedencia) {
        this.minutosAntecedencia = minutosAntecedencia;
    }

    public boolean isDisparado() {
        return disparado;
    }

    public void setDisparado(boolean disparado) {
        this.disparado = disparado;
    }

    public String getFormattedTriggerTime() {
        return horarioDisparo.format(DISPLAY_FMT);
    }

    public String getOffsetLabel() {
        if (minutosAntecedencia <= 0) return "Na hora";
        if (minutosAntecedencia < 60) return minutosAntecedencia + " min antes";
        if (minutosAntecedencia == 60) return "1 hora antes";
        if (minutosAntecedencia < 1440) return (minutosAntecedencia / 60) + " horas antes";
        return (minutosAntecedencia / 1440) + " dia(s) antes";
    }
}