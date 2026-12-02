package com.sgr.utilitytools_v1.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pasta única de dados do aplicativo: {@code <Documentos>/UtilityTools}.
 *
 * <p>A pasta Documentos é descoberta em cada sistema (no Windows pode estar redirecionada para o OneDrive e
 * ter outro nome; no Linux o nome vem do {@code user-dirs.dirs}). Para usar outro lugar, defina a propriedade
 * {@code -Dutilitytools.dataDir=/caminho} ou a variável de ambiente {@code UTILITYTOOLS_DATA_DIR}.
 *
 * <p>Versões anteriores gravavam em {@code ~/.utilitytools} e {@code ~/.utility-tools};
 * {@link #migrateLegacyData()} move o conteúdo para a pasta nova (uma vez, sem sobrescrever nada).
 */
public final class AppPaths {

    private static final System.Logger LOG = System.getLogger(AppPaths.class.getName());

    /** Nome da pasta do app dentro de Documentos. */
    public static final String APP_FOLDER = "UtilityTools";
    public static final String DATA_DIR_PROPERTY = "utilitytools.dataDir";
    public static final String DATA_DIR_ENV = "UTILITYTOOLS_DATA_DIR";

    /** Pastas usadas por versões antigas, dentro da pasta do usuário. */
    static final List<String> LEGACY_DIR_NAMES = List.of(".utilitytools", ".utility-tools");

    private static final Pattern XDG_DOCUMENTS = Pattern.compile("^\\s*XDG_DOCUMENTS_DIR\\s*=\\s*\"?([^\"\\n]+)\"?\\s*$");

    private AppPaths() {}

    // ==================== pasta de dados ====================

    public static Path dataRoot() {
        String override = System.getProperty(DATA_DIR_PROPERTY);
        if (override == null || override.isBlank()) {
            override = System.getenv(DATA_DIR_ENV);
        }
        if (override != null && !override.isBlank()) {
            return Path.of(override.trim());
        }
        return documentsFolder().resolve(APP_FOLDER);
    }

    /** Atalho: {@code <dados>/<primeiro>/<demais...>}. */
    public static Path resolve(String first, String... more) {
        return dataRoot().resolve(Path.of(first, more));
    }

    // ==================== pasta Documentos ====================

    /** Pasta Documentos do usuário atual (a real no Windows, inclusive quando redirecionada). */
    public static Path documentsFolder() {
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            try {
                // No Windows devolve a pasta "Documentos" de verdade (respeita OneDrive e nome traduzido).
                Path fromShell = javax.swing.filechooser.FileSystemView.getFileSystemView()
                        .getDefaultDirectory().toPath();
                if (Files.isDirectory(fromShell)) {
                    return fromShell;
                }
            } catch (RuntimeException | LinkageError e) {
                LOG.log(System.Logger.Level.WARNING, "Não foi possível consultar a pasta Documentos do Windows", e);
            }
        }
        return documentsFolder(Path.of(System.getProperty("user.home")));
    }

    /**
     * Descobre a pasta Documentos a partir da pasta do usuário: configuração XDG (Linux),
     * depois {@code Documents} / {@code Documentos}; se nenhuma existir, usa {@code home/Documents}.
     */
    public static Path documentsFolder(Path home) {
        Path xdg = xdgDocumentsDir(home);
        if (xdg != null && Files.isDirectory(xdg)) {
            return xdg;
        }
        for (String name : List.of("Documents", "Documentos")) {
            Path candidate = home.resolve(name);
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return home.resolve("Documents");
    }

    /** Pasta de dados para uma pasta de usuário específica (usado em testes e na migração). */
    public static Path dataRoot(Path home) {
        return documentsFolder(home).resolve(APP_FOLDER);
    }

    private static Path xdgDocumentsDir(Path home) {
        Path config = home.resolve(".config").resolve("user-dirs.dirs");
        if (!Files.isRegularFile(config)) {
            return null;
        }
        try {
            for (String line : Files.readAllLines(config, StandardCharsets.UTF_8)) {
                Matcher m = XDG_DOCUMENTS.matcher(line);
                if (m.matches()) {
                    String raw = m.group(1).trim().replace("$HOME", home.toString());
                    return Path.of(raw);
                }
            }
        } catch (IOException | RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Não foi possível ler " + config, e);
        }
        return null;
    }

    // ==================== migração ====================

    public static int migrateLegacyData() {
        return migrateLegacyData(Path.of(System.getProperty("user.home")), dataRoot());
    }

    /**
     * Move cada item das pastas antigas ({@code ~/.utilitytools}, {@code ~/.utility-tools}) para {@code target}
     * quando o destino ainda não existe. Se já existir algo no destino, o item antigo fica onde está (nada é
     * sobrescrito) e um aviso vai para o log. Pastas antigas que ficarem vazias são removidas.
     *
     * @return quantidade de itens movidos
     */
    public static int migrateLegacyData(Path home, Path target) {
        int moved = 0;
        for (String legacyName : LEGACY_DIR_NAMES) {
            Path legacy = home.resolve(legacyName);
            if (!Files.isDirectory(legacy) || sameFile(legacy, target)) {
                continue;
            }
            try {
                Files.createDirectories(target);
                try (DirectoryStream<Path> items = Files.newDirectoryStream(legacy)) {
                    for (Path item : items) {
                        Path destination = target.resolve(item.getFileName().toString());
                        if (Files.exists(destination)) {
                            LOG.log(System.Logger.Level.WARNING,
                                    "Migração ignorada para {0}: já existe em {1}", item, destination);
                            continue;
                        }
                        moveTree(item, destination);
                        moved++;
                    }
                }
                try (DirectoryStream<Path> rest = Files.newDirectoryStream(legacy)) {
                    if (!rest.iterator().hasNext()) {
                        Files.delete(legacy);
                    }
                }
            } catch (IOException e) {
                LOG.log(System.Logger.Level.ERROR, "Falha ao migrar os dados de " + legacy, e);
            }
        }
        return moved;
    }

    private static boolean sameFile(Path a, Path b) {
        try {
            return Files.exists(b) && Files.isSameFile(a, b);
        } catch (IOException e) {
            return false;
        }
    }

    /** Move arquivo ou pasta; se não der para mover (ex.: outro disco), copia e apaga o original. */
    private static void moveTree(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
            return;
        } catch (AtomicMoveNotSupportedException e) {
            // segue para cópia + remoção
        }
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(destination.resolve(source.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, destination.resolve(source.relativize(file).toString()));
                return FileVisitResult.CONTINUE;
            }
        });
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
