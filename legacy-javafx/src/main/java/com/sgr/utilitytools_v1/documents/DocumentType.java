package com.sgr.utilitytools_v1.documents;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public enum DocumentType {
    PDF("PDF", "*.pdf", "#D9383A"),
    DOCX("DOCX", "*.docx", "#2B579A"),
    PPTX("PPTX", "*.pptx", "#D24726"),
    TXT("TXT", "*.txt", "#4B5563");

    private final String label;
    private final String globPattern;
    private final String badgeColor;

    DocumentType(String label, String globPattern, String badgeColor) {
        this.label = label;
        this.globPattern = globPattern;
        this.badgeColor = badgeColor;
    }

    public String getLabel() {
        return label;
    }

    public String getGlobPattern() {
        return globPattern;
    }

    public String getBadgeColor() {
        return badgeColor;
    }

    public static Optional<DocumentType> fromFileName(String fileName) {
        if (fileName == null) {
            return Optional.empty();
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return Optional.empty();
        }
        String ext = fileName.substring(dotIndex + 1).trim().toUpperCase(Locale.ROOT);
        return fromExtension(ext);
    }

    public static Optional<DocumentType> fromExtension(String ext) {
        if (ext == null || ext.isBlank()) {
            return Optional.empty();
        }
        String normalized = ext.startsWith(".") ? ext.substring(1) : ext;
        return Arrays.stream(values())
                .filter(type -> type.name().equalsIgnoreCase(normalized.trim()))
                .findFirst();
    }

    public static List<String> allGlobPatterns() {
        return Arrays.stream(values())
                .map(DocumentType::getGlobPattern)
                .toList();
    }
}
