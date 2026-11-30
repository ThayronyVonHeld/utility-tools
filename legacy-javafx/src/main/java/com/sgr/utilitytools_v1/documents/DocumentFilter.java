package com.sgr.utilitytools_v1.documents;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Regra de pesquisa, filtro e ordenação dos documentos (sem JavaFX, fácil de testar). */
public final class DocumentFilter {

    private DocumentFilter() {}

    static String normalize(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    public static List<Documents> apply(List<Documents> all, DocumentQuery query) {
        return apply(all, query, ZoneId.systemDefault());
    }

    public static List<Documents> apply(List<Documents> all, DocumentQuery query, ZoneId zone) {
        String text = normalize(query.text());
        LocalDate from = query.from();
        LocalDate to = query.to();
        if (from != null && to != null && from.isAfter(to)) { // usuário inverteu as datas: ajuda em vez de esvaziar a lista
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }
        final LocalDate fromDate = from;
        final LocalDate toDate = to;

        List<Documents> result = new ArrayList<>();
        for (Documents d : all) {
            if (!text.isEmpty() && !normalize(d.getOriginalName()).contains(text)) continue;
            if (query.format() != null && d.getFormat() != query.format()) continue;
            LocalDate inserted = d.getInsertedAt().atZone(zone).toLocalDate();
            if (fromDate != null && inserted.isBefore(fromDate)) continue;
            if (toDate != null && inserted.isAfter(toDate)) continue;
            result.add(d);
        }

        DocumentSort sort = query.sortBy() != null ? query.sortBy() : DocumentSort.DATE;
        result.sort(query.ascending() ? sort.comparator() : sort.comparator().reversed());
        return Collections.unmodifiableList(result);
    }
}
