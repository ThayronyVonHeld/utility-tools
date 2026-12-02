package com.sgr.utilitytools_v1.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Leitura e gravação de arquivos JSON que contêm uma lista de objetos (um por registro). */
public final class JsonFiles {

    private static final System.Logger LOG = System.getLogger(JsonFiles.class.getName());
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private JsonFiles() {}

    /**
     * Lê o arquivo como lista de objetos. Arquivo ausente ou vazio = lista vazia.
     *
     * <p>Se o conteúdo estiver corrompido, o arquivo é preservado como {@code <nome>.corrompido-<data>}
     * (para recuperação manual) e a lista volta vazia, assim o app continua abrindo e o próximo salvamento
     * não destrói o original.
     */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> readObjects(Path file) throws IOException {
        if (Files.notExists(file)) {
            return new ArrayList<>();
        }
        String text = Files.readString(file, StandardCharsets.UTF_8);
        if (text.isBlank()) {
            return new ArrayList<>();
        }
        try {
            Object root = Json.parse(text);
            if (!(root instanceof List<?> items)) {
                throw new Json.JsonException("esperava uma lista de objetos");
            }
            List<Map<String, Object>> result = new ArrayList<>();
            for (Object item : items) {
                if (!(item instanceof Map<?, ?> map)) {
                    throw new Json.JsonException("item da lista não é um objeto");
                }
                result.add((Map<String, Object>) map);
            }
            return result;
        } catch (Json.JsonException e) {
            preserveCorrupted(file, e.getMessage());
            return new ArrayList<>();
        }
    }

    /** Guarda uma cópia do arquivo ilegível ao lado dele e devolve o caminho da cópia. */
    public static Path preserveCorrupted(Path file, String reason) throws IOException {
        Path backup = file.resolveSibling(file.getFileName() + ".corrompido-" + LocalDateTime.now().format(STAMP));
        Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        LOG.log(System.Logger.Level.ERROR,
                "{0} está corrompido ({1}). Cópia preservada em {2}; seguindo com dados vazios/padrão.",
                file, reason, backup);
        return backup;
    }

    public static void writeObjects(Path file, List<Map<String, Object>> objects) throws IOException {
        AtomicFiles.writeString(file, Json.stringifyPretty(objects));
    }
}
