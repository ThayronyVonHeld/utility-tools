package com.sgr.utilitytools_v1.documents;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Metadados em arquivo de texto (uma linha por documento, campos separados por TAB):
 * id, nome original (base64), nome armazenado (base64), caminho (base64), extensão, tamanho, inserção (ISO-8601).
 * Linhas inválidas são ignoradas para um arquivo ruim não impedir o app de abrir.
 */
public final class LocalDocumentRepository implements DocumentRepository {

    private static final System.Logger LOG = System.getLogger(LocalDocumentRepository.class.getName());

    private final Path file;

    public LocalDocumentRepository(Path file) {
        this.file = file;
    }

    public static Path defaultPath() {
        return Path.of(System.getProperty("user.home"), ".utilitytools", "documents.tsv");
    }

    @Override
    public synchronized List<Documents> findAll() throws IOException {
        List<Documents> docs = new ArrayList<>();
        if (!Files.exists(file)) {
            return docs;
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            try {
                docs.add(parse(line));
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Linha de documento ignorada: " + line, e);
            }
        }
        return docs;
    }

    @Override
    public synchronized void save(Documents document) throws IOException {
        List<Documents> all = findAll();
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equals(document.getId())) {
                all.set(i, document);
                replaced = true;
                break;
            }
        }
        if (!replaced) all.add(document);
        writeAll(all);
    }

    @Override
    public synchronized void deleteById(String id) throws IOException {
        List<Documents> all = findAll();
        if (all.removeIf(d -> d.getId().equals(id))) {
            writeAll(all);
        }
    }

    private void writeAll(List<Documents> docs) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (Documents d : docs) {
            sb.append(format(d)).append('\n');
        }

        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path tmp = Files.createTempFile(parent, "documents", ".tmp");
        try {
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static String b64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String unb64(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private static String format(Documents d) {
        return String.join("\t",
                d.getId(),
                b64(d.getOriginalName()),
                b64(d.getStoredName()),
                b64(d.getPath()),
                d.getExtension(),
                String.valueOf(d.getSizeBytes()),
                d.getInsertedAt().toString());
    }

    private static Documents parse(String line) {
        String[] f = line.split("\t", -1);
        if (f.length != 7) {
            throw new IllegalArgumentException("número de campos inválido: " + f.length);
        }
        return new Documents(
                f[0],
                unb64(f[1]),
                unb64(f[2]),
                unb64(f[3]),
                f[4],
                Long.parseLong(f[5]),
                Instant.parse(f[6]));
    }
}
