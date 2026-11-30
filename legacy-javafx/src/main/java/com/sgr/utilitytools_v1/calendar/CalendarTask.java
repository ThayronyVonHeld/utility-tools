package com.sgr.utilitytools_v1.calendar;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class CalendarTask {

    public enum Status {
        TODO("A Fazer"),
        IN_PROGRESS("Em Andamento"),
        DONE("Concluído");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        public Status next() {
            return switch (this) {
                case TODO -> IN_PROGRESS;
                case IN_PROGRESS -> DONE;
                case DONE -> DONE;
            };
        }

        public Status previous() {
            return switch (this) {
                case TODO -> TODO;
                case IN_PROGRESS -> TODO;
                case DONE -> IN_PROGRESS;
            };
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum Priority {
        LOW("Baixa", "#10B981"),
        MEDIUM("Média", "#F59E0B"),
        HIGH("Alta", "#EF4444");

        private final String label;
        private final String color;

        Priority(String label, String color) {
            this.label = label;
            this.color = color;
        }

        public String getLabel() {
            return label;
        }

        public String getColor() {
            return color;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private String id;
    private String titulo;
    private String descricao;
    private Status status;
    private Priority priority;
    private LocalDate prazoData;
    private LocalTime prazoHora;
    private LocalDateTime criadoEm;

    public CalendarTask() {
        this.status = Status.TODO;
        this.priority = Priority.MEDIUM;
        this.criadoEm = LocalDateTime.now();
    }

    public CalendarTask(
            String id,
            String titulo,
            String descricao,
            Status status,
            Priority priority,
            LocalDate prazoData,
            LocalTime prazoHora,
            LocalDateTime criadoEm
    ) {
        this.id = Objects.requireNonNull(id, "id não pode ser nulo");
        this.titulo = Objects.requireNonNull(titulo, "titulo não pode ser nulo");
        this.descricao = descricao != null ? descricao : "";
        this.status = status != null ? status : Status.TODO;
        this.priority = priority != null ? priority : Priority.MEDIUM;
        this.prazoData = prazoData;
        this.prazoHora = prazoData != null ? prazoHora : null;
        this.criadoEm = criadoEm != null ? criadoEm : LocalDateTime.now();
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

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public LocalDate getPrazoData() {
        return prazoData;
    }

    public void setPrazoData(LocalDate prazoData) {
        this.prazoData = prazoData;
    }

    public LocalTime getPrazoHora() {
        return prazoHora;
    }

    public void setPrazoHora(LocalTime prazoHora) {
        this.prazoHora = prazoHora;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    public boolean hasDeadline() {
        return prazoData != null;
    }

    public LocalDateTime getEffectiveDeadlineDateTime() {
        if (prazoData == null) {
            return null;
        }
        return prazoData.atTime(prazoHora != null ? prazoHora : LocalTime.of(23, 59));
    }

    public boolean isOverdue(LocalDateTime reference) {
        if (status == Status.DONE || prazoData == null) {
            return false;
        }
        return getEffectiveDeadlineDateTime().isBefore(reference);
    }

    public String getFormattedDeadline() {
        if (prazoData == null) {
            return "Sem prazo";
        }
        if (prazoHora == null) {
            return prazoData.format(DATE_FMT);
        }
        return prazoData.format(DATE_FMT) + " às " + prazoHora.format(TIME_FMT);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CalendarTask that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}