package com.sgr.utilitytools_v1.documents;

import java.time.LocalDate;

/**
 * Pesquisa, filtros e ordenação aplicados à lista.
 *
 * @param text      trecho do nome (vazio = todos)
 * @param format    formato exigido (null = todos)
 * @param from      data de inserção mínima, inclusive (null = sem limite)
 * @param to        data de inserção máxima, inclusive (null = sem limite)
 * @param sortBy    critério de ordenação (null = data)
 * @param ascending true = crescente
 */
public record DocumentQuery(String text, DocumentFormat format, LocalDate from, LocalDate to,
                            DocumentSort sortBy, boolean ascending) {

    /** Sem filtros, mais recentes primeiro. */
    public static DocumentQuery defaults() {
        return new DocumentQuery("", null, null, null, DocumentSort.DATE, false);
    }
}
