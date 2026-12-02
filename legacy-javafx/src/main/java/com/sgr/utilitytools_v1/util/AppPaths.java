package com.sgr.utilitytools_v1.util;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Pasta única de dados do aplicativo: {@code ~/.utilitytools}.
 * Versões antigas gravavam Calendário, Dashboard e Notas em {@code ~/.utility-tools};
 * {@link #migrateLegacyData()} move esses dados para a pasta nova (uma vez, sem sobrescrever nada).
 */
public final class AppPaths {

    private static final System.Logger LOG = System.getLogger(AppPaths.class.getName());

    public static final String DATA_DIR_NAME = ".utilitytools";
    public static final String LEGACY_DIR_NAME = ".utility-tools";

    private AppPaths() {}

    public static Path dataRoot() {
        return dataRoot(Path.of(System.getProperty("user.home")));
    }

    public static Path dataRoot(Path home) {
        return home.resolve(DATA_DIR_NAME);
    }

    /** Atalho: {@code ~/.utilitytools/<primeiro>/<demais...>}. */
    public static Path resolve(String first, String... more) {
        return dataRoot().resolve(Path.of(first, more));
    }

    public static void migrateLegacyData() {
        migrateLegacyData(Path.of(System.getProperty("user.home")));
    }

    /**
     * Move cada item de {@code ~/.utility-tools} para {@code ~/.utilitytools} quando o destino ainda não existe.
     * Se algo já existir no destino, o item antigo é mantido onde está (nada é sobrescrito) e um aviso vai para o log.
     *
     * @return quantidade de itens movidos
     */
    public static int migrateLegacyData(Path home) {
        Path legacy = home.resolve(LEGACY_DIR_NAME);
        if (!Files.isDirectory(legacy)) {
            return 0;
        }
        Path target = dataRoot(home);
        int moved = 0;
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
                    Files.move(item, destination, StandardCopyOption.ATOMIC_MOVE);
                    moved++;
                }
            }
            // Remove a pasta antiga só se ficou vazia.
            try (DirectoryStream<Path> rest = Files.newDirectoryStream(legacy)) {
                if (!rest.iterator().hasNext()) {
                    Files.delete(legacy);
                }
            }
        } catch (IOException e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao migrar os dados de " + legacy, e);
        }
        return moved;
    }
}
