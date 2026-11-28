package com.sgr.utilitytools_v1.documents;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Persistência local em disco:
 * - Arquivos copiados: <baseDir>/files/
 * - Miniaturas em cache: <baseDir>/previews/
 * - Metadados: <baseDir>/metadata.json
 */
public class LocalDocumentStore implements DocumentRepository {

    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final Pattern OBJECT_PATTERN = Pattern.compile("\\{[^{}]*}");
    private static final Pattern FIELD_PATTERN = Pattern.compile(
            "\"([^\"]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"\\\\])*)\"|(-?\\d+))"
    );

    private final Path baseDirectory;
    private final Path filesDirectory;
    private final Path previewsDirectory;
    private final Path metadataFile;

    public LocalDocumentStore() {
        this(defaultStoragePath());
    }

    public LocalDocumentStore(Path baseDirectory) {
        this.baseDirectory = baseDirectory;
        this.filesDirectory = baseDirectory.resolve("files");
        this.previewsDirectory = baseDirectory.resolve("previews");
        this.metadataFile = baseDirectory.resolve("metadata.json");
    }

    public static Path defaultStoragePath() {
        return Paths.get(System.getProperty("user.home"), ".utility-tools", "documents");
    }

    public Path getBaseDirectory() {
        return baseDirectory;
    }

    public Path getFilesDirectory() {
        return filesDirectory;
    }

    public Path getPreviewsDirectory() {
        return previewsDirectory;
    }

    public synchronized void ensureDirectories() throws IOException {
        Files.createDirectories(filesDirectory);
        Files.createDirectories(previewsDirectory);
        if (Files.notExists(metadataFile)) {
            writeJsonAtomically("[]\n");
        }
    }

    @Override
    public synchronized List<Documents> findAll() throws IOException {
        ensureDirectories();
        String content = Files.readString(metadataFile, StandardCharsets.UTF_8).trim();
        if (content.isEmpty() || "[]".equals(content)) {
            return new ArrayList<>();
        }
        return parseJsonArray(content);
    }

    @Override
    public synchronized Optional<Documents> findById(String id) throws IOException {
        return findAll().stream()
                .filter(doc -> doc.getId().equals(id))
                .findFirst();
    }

    @Override
    public synchronized Documents save(Documents document) throws IOException {
        List<Documents> all = findAll();
        all.removeIf(existing -> existing.getId().equals(document.getId()));
        all.add(document);
        persistAll(all);
        return document;
    }

    @Override
    public synchronized boolean deleteById(String id) throws IOException {
        List<Documents> all = findAll();
        boolean removed = all.removeIf(doc -> doc.getId().equals(id));
        if (removed) {
            persistAll(all);
        }
        return removed;
    }

    private void persistAll(List<Documents> documents) throws IOException {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < documents.size(); i++) {
            Documents doc = documents.get(i);
            sb.append("  {\n")
                    .append("    \"id\": \"").append(escapeJson(doc.getId())).append("\",\n")
                    .append("    \"nomeOriginal\": \"").append(escapeJson(doc.getNomeOriginal())).append("\",\n")
                    .append("    \"nomeArquivoArmazenado\": \"").append(escapeJson(doc.getNomeArquivoArmazenado())).append("\",\n")
                    .append("    \"caminhoArquivo\": \"").append(escapeJson(doc.getCaminhoArquivo())).append("\",\n")
                    .append("    \"extensao\": \"").append(escapeJson(doc.getExtensao().name())).append("\",\n")
                    .append("    \"tamanho\": ").append(doc.getTamanho()).append(",\n")
                    .append("    \"dataInsercao\": \"").append(escapeJson(doc.getDataInsercao().format(ISO_FORMAT))).append("\"\n")
                    .append("  }");
            if (i < documents.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        writeJsonAtomically(sb.toString());
    }

    private void writeJsonAtomically(String json) throws IOException {
        Files.createDirectories(baseDirectory);
        Path tempFile = baseDirectory.resolve("metadata.json.tmp");
        Files.writeString(tempFile, json, StandardCharsets.UTF_8);
        try {
            Files.move(tempFile, metadataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            Files.move(tempFile, metadataFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private List<Documents> parseJsonArray(String json) throws IOException {
        List<Documents> list = new ArrayList<>();
        Matcher objMatcher = OBJECT_PATTERN.matcher(json);
        while (objMatcher.find()) {
            String objText = objMatcher.group();
            Map<String, String> fields = new LinkedHashMap<>();
            Matcher fieldMatcher = FIELD_PATTERN.matcher(objText);
            while (fieldMatcher.find()) {
                String key = fieldMatcher.group(1);
                String strVal = fieldMatcher.group(2);
                String numVal = fieldMatcher.group(3);
                fields.put(key, strVal != null ? unescapeJson(strVal) : numVal);
            }

            if (fields.containsKey("id") && fields.containsKey("nomeOriginal")) {
                DocumentType type = DocumentType.fromExtension(fields.get("extensao"))
                        .orElseThrow(() -> new IOException("Extensão inválida no metadata.json: " + fields.get("extensao")));
                long size = Long.parseLong(fields.getOrDefault("tamanho", "0"));
                LocalDateTime insertedAt = LocalDateTime.parse(fields.get("dataInsercao"), ISO_FORMAT);

                list.add(new Documents(
                        fields.get("id"),
                        fields.get("nomeOriginal"),
                        fields.get("nomeArquivoArmazenado"),
                        fields.get("caminhoArquivo"),
                        type,
                        size,
                        insertedAt
                ));
            }
        }
        return list;
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    private static String unescapeJson(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length()) {
                char next = value.charAt(++i);
                switch (next) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (i + 4 < value.length()) {
                            String hex = value.substring(i + 1, i + 5);
                            sb.append((char) Integer.parseInt(hex, 16));
                            i += 4;
                        }
                    }
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}