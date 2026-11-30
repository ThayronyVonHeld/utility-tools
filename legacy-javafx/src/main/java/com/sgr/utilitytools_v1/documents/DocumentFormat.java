package com.sgr.utilitytools_v1.documents;

import java.util.Locale;
import java.util.Optional;

/** Formatos de documento aceitos pela biblioteca. */
public enum DocumentFormat {
    PDF("pdf"),
    DOCX("docx"),
    PPTX("pptx"),
    TXT("txt");

    private final String extension;

    DocumentFormat(String extension) {
        this.extension = extension;
    }

    /** Extensão em minúsculas, sem o ponto. */
    public String extension() {
        return extension;
    }

    /** Texto exibido na interface (ex.: "PDF"). */
    public String label() {
        return name();
    }

    public static Optional<DocumentFormat> fromExtension(String ext) {
        if (ext == null) return Optional.empty();
        String e = ext.trim().toLowerCase(Locale.ROOT);
        if (e.startsWith(".")) e = e.substring(1);
        for (DocumentFormat f : values()) {
            if (f.extension.equals(e)) return Optional.of(f);
        }
        return Optional.empty();
    }

    public static Optional<DocumentFormat> fromFileName(String fileName) {
        return fromExtension(extensionOf(fileName));
    }

    public static Optional<DocumentFormat> fromLabel(String label) {
        return fromExtension(label);
    }

    /** Extensão do nome (sem o ponto, em minúsculas) ou "" se não houver. */
    public static String extensionOf(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) return "";
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
