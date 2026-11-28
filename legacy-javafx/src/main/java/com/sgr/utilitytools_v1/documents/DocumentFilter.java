package com.sgr.utilitytools_v1.documents;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class DocumentFilter {

    public enum DatePreset {
        ALL("Todas as datas"),
        TODAY("Hoje"),
        LAST_7_DAYS("Últimos 7 dias"),
        LAST_30_DAYS("Últimos 30 dias"),
        THIS_MONTH("Este mês"),
        CUSTOM("Período personalizado");

        private final String label;

        DatePreset(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum SortOption {
        DATE_DESC("Data (mais recentes)"),
        DATE_ASC("Data (mais antigos)"),
        NAME_ASC("Nome (A → Z)"),
        NAME_DESC("Nome (Z → A)"),
        SIZE_DESC("Tamanho (maior → menor)"),
        SIZE_ASC("Tamanho (menor → maior)");

        private final String label;

        SortOption(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private DocumentFilter() {
    }

    public static List<Documents> filterAndSort(
            List<Documents> source,
            String searchQuery,
            DocumentType formatFilter,
            DatePreset datePreset,
            LocalDate customStartDate,
            LocalDate customEndDate,
            SortOption sortOption
    ) {
        return filterAndSort(
                source,
                searchQuery,
                formatFilter,
                datePreset,
                customStartDate,
                customEndDate,
                sortOption,
                LocalDate.now()
        );
    }

    static List<Documents> filterAndSort(
            List<Documents> source,
            String searchQuery,
            DocumentType formatFilter,
            DatePreset datePreset,
            LocalDate customStartDate,
            LocalDate customEndDate,
            SortOption sortOption,
            LocalDate referenceDate
    ) {
        Objects.requireNonNull(source, "source não pode ser nulo");

        String normalizedQuery = normalizeText(searchQuery);
        DatePreset effectivePreset = datePreset != null ? datePreset : DatePreset.ALL;
        SortOption effectiveSort = sortOption != null ? sortOption : SortOption.DATE_DESC;

        return source.stream()
                .filter(doc -> matchesName(doc, normalizedQuery))
                .filter(doc -> formatFilter == null || doc.getExtensao() == formatFilter)
                .filter(doc -> matchesDate(doc, effectivePreset, customStartDate, customEndDate, referenceDate))
                .sorted(comparatorFor(effectiveSort))
                .toList();
    }

    private static boolean matchesName(Documents doc, String normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        String normalizedName = normalizeText(doc.getNomeOriginal());
        return normalizedName.contains(normalizedQuery);
    }

    private static boolean matchesDate(
            Documents doc,
            DatePreset preset,
            LocalDate customStart,
            LocalDate customEnd,
            LocalDate today
    ) {
        if (doc.getDataInsercao() == null || preset == DatePreset.ALL) {
            return true;
        }
        LocalDate insertedDate = doc.getDataInsercao().toLocalDate();

        return switch (preset) {
            case ALL -> true;
            case TODAY -> insertedDate.isEqual(today);
            case LAST_7_DAYS -> !insertedDate.isBefore(today.minusDays(6)) && !insertedDate.isAfter(today);
            case LAST_30_DAYS -> !insertedDate.isBefore(today.minusDays(29)) && !insertedDate.isAfter(today);
            case THIS_MONTH -> insertedDate.getYear() == today.getYear()
                    && insertedDate.getMonth() == today.getMonth();
            case CUSTOM -> {
                boolean afterStart = customStart == null || !insertedDate.isBefore(customStart);
                boolean beforeEnd = customEnd == null || !insertedDate.isAfter(customEnd);
                yield afterStart && beforeEnd;
            }
        };
    }

    private static Comparator<Documents> comparatorFor(SortOption option) {
        Comparator<Documents> byNameAsc = Comparator.comparing(
                doc -> normalizeText(doc.getNomeOriginal())
        );

        return switch (option) {
            case DATE_DESC -> Comparator.comparing(Documents::getDataInsercao).reversed()
                    .thenComparing(byNameAsc);
            case DATE_ASC -> Comparator.comparing(Documents::getDataInsercao)
                    .thenComparing(byNameAsc);
            case NAME_ASC -> byNameAsc;
            case NAME_DESC -> byNameAsc.reversed();
            case SIZE_DESC -> Comparator.comparingLong(Documents::getTamanho).reversed()
                    .thenComparing(byNameAsc);
            case SIZE_ASC -> Comparator.comparingLong(Documents::getTamanho)
                    .thenComparing(byNameAsc);
        };
    }

    static String normalizeText(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}