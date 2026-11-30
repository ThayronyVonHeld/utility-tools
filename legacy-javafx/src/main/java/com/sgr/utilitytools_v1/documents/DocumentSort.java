package com.sgr.utilitytools_v1.documents;

import java.util.Comparator;

/** Critérios de ordenação da biblioteca. */
public enum DocumentSort {
    NAME("Nome"),
    DATE("Data"),
    SIZE("Tamanho");

    private final String label;

    DocumentSort(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Comparador crescente (nome ignora acentos e maiúsculas; empates desempatam pelo nome). */
    Comparator<Documents> comparator() {
        Comparator<Documents> byName = Comparator
                .comparing((Documents d) -> DocumentFilter.normalize(d.getOriginalName()))
                .thenComparing(Documents::getOriginalName)
                .thenComparing(Documents::getId);
        return switch (this) {
            case NAME -> byName;
            case DATE -> Comparator.comparing(Documents::getInsertedAt).thenComparing(byName);
            case SIZE -> Comparator.comparingLong(Documents::getSizeBytes).thenComparing(byName);
        };
    }
}
