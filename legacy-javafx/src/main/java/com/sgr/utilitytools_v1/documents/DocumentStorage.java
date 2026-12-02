package com.sgr.utilitytools_v1.documents;

import com.sgr.utilitytools_v1.util.AppPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Pasta própria da aplicação onde as cópias dos documentos (e as miniaturas) ficam guardadas.
 * Os arquivos são salvos como {@code <id>.<extensão>}: nomes iguais enviados duas vezes não se sobrescrevem
 * e o nome original (que pode ter caracteres problemáticos) fica só nos metadados.
 */
public final class DocumentStorage {

    private final Path filesDir;
    private final Path thumbsDir;

    public DocumentStorage(Path root) {
        Path abs = root.toAbsolutePath().normalize();
        this.filesDir = abs.resolve("files");
        this.thumbsDir = abs.resolve("thumbnails");
    }

    public static Path defaultRoot() {
        return AppPaths.resolve("documents");
    }

    /** Copia o arquivo de origem para a pasta da aplicação e devolve o destino. Não sobrescreve nada. */
    public Path copyIn(Path source, String storedName) throws IOException {
        Files.createDirectories(filesDir);
        Path target = resolve(storedName);
        Files.copy(source, target);
        return target;
    }

    /** Caminho do arquivo guardado. Rejeita nomes que escapem da pasta (ex.: "../x"). */
    public Path resolve(String storedName) {
        Path p = filesDir.resolve(storedName).normalize();
        if (!p.getParent().equals(filesDir)) {
            throw new IllegalArgumentException("Nome de arquivo inválido: " + storedName);
        }
        return p;
    }

    public boolean exists(String storedName) {
        return Files.isRegularFile(resolve(storedName));
    }

    public void deleteFile(String storedName) throws IOException {
        Files.deleteIfExists(resolve(storedName));
    }

    public Path thumbnailPath(String id) {
        Path p = thumbsDir.resolve(id + ".png").normalize();
        if (!p.getParent().equals(thumbsDir)) {
            throw new IllegalArgumentException("Id inválido: " + id);
        }
        return p;
    }

    public void deleteThumbnail(String id) throws IOException {
        Files.deleteIfExists(thumbnailPath(id));
    }
}
