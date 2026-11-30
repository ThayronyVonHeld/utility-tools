package com.sgr.utilitytools_v1.documents;

import java.util.Locale;

/** Formata tamanhos de arquivo para exibição (ex.: "1,4 MB"). */
public final class FileSize {

    private static final String[] UNITS = {"B", "KB", "MB", "GB", "TB"};
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private FileSize() {}

    public static String format(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double value = bytes;
        int unit = 0;
        while (value >= 1024 && unit < UNITS.length - 1) {
            value /= 1024;
            unit++;
        }
        return String.format(PT_BR, "%.1f %s", value, UNITS[unit]);
    }
}
