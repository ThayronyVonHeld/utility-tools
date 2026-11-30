package com.sgr.utilitytools_v1.documents;

import java.time.Instant;
import java.util.Objects;

/**
 * Metadados de um documento cadastrado. O arquivo em si fica em disco (veja {@link DocumentStorage});
 * estes são exatamente os campos que, no futuro, serão gravados no MongoDB:
 * id, nome original, nome armazenado, caminho, extensão, tamanho e data de inserção.
 */
public final class Documents {

    private final String id;
    private final String originalName;
    private final String storedName;
    private final String path;
    private final String extension;
    private final long sizeBytes;
    private final Instant insertedAt;

    public Documents(String id, String originalName, String storedName, String path,
                     String extension, long sizeBytes, Instant insertedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.originalName = Objects.requireNonNull(originalName, "originalName");
        this.storedName = Objects.requireNonNull(storedName, "storedName");
        this.path = Objects.requireNonNull(path, "path");
        this.extension = Objects.requireNonNull(extension, "extension");
        this.sizeBytes = sizeBytes;
        this.insertedAt = Objects.requireNonNull(insertedAt, "insertedAt");
    }

    public String getId() { return id; }
    public String getOriginalName() { return originalName; }
    public String getStoredName() { return storedName; }
    public String getPath() { return path; }
    public String getExtension() { return extension; }
    public long getSizeBytes() { return sizeBytes; }
    public Instant getInsertedAt() { return insertedAt; }

    /** Formato reconhecido, ou null se a extensão não for suportada. */
    public DocumentFormat getFormat() {
        return DocumentFormat.fromExtension(extension).orElse(null);
    }

    /** Nome sem a extensão, para exibir no card. */
    public String getDisplayName() {
        int dot = originalName.lastIndexOf('.');
        return dot > 0 ? originalName.substring(0, dot) : originalName;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Documents d && d.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return originalName;
    }
}
