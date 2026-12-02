package com.sgr.utilitytools_v1.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

/**
 * Configurações do app em duas camadas:
 * <ol>
 *   <li>valores do usuário em {@code <Documentos>/UtilityTools/config.properties} (têm prioridade);</li>
 *   <li>valores padrão embutidos em {@code app/config.properties}.</li>
 * </ol>
 * Assim as URLs da Intranet e da Folha de Ponto podem ser definidas pelo próprio app, sem editar o código.
 */
public final class AppConfig {

    /** Chaves (não as URLs!) usadas em {@link #get(String)}. */
    public static final String INTRANET_URL = "intranet.url";
    public static final String TIMESHEET_URL = "timesheet.url";

    private static final System.Logger LOG = System.getLogger(AppConfig.class.getName());
    private static final String DEFAULTS_RESOURCE = "/com/sgr/utilitytools_v1/app/config.properties";

    private static final Properties DEFAULTS = new Properties();
    private static final Properties USER = new Properties();
    private static Path userFile = AppPaths.resolve("config.properties");

    static {
        loadDefaults();
        loadUser();
    }

    private AppConfig() {}

    /** Valor configurado (usuário primeiro, depois o padrão); string vazia se não existir. */
    public static synchronized String get(String key) {
        return USER.getProperty(key, DEFAULTS.getProperty(key, "")).trim();
    }

    /** Grava o valor no arquivo do usuário. */
    public static synchronized void setUserValue(String key, String value) throws IOException {
        USER.setProperty(key, value);
        Files.createDirectories(userFile.toAbsolutePath().getParent());
        StringBuilder out = new StringBuilder("# Configurações do usuário (sobrescrevem os padrões do app)\n");
        for (String name : USER.stringPropertyNames().stream().sorted().toList()) {
            out.append(escapeKey(name)).append('=').append(escapeValue(USER.getProperty(name))).append('\n');
        }
        AtomicFiles.writeString(userFile, out.toString());
    }

    /**
     * Aceita "intranet.empresa.com" (assume https) ou um endereço http(s) completo.
     * Devolve vazio se não for um endereço web válido.
     */
    public static Optional<String> normalizeHttpUrl(String input) {
        if (input == null) return Optional.empty();
        String text = input.trim();
        if (text.isEmpty() || text.contains(" ")) return Optional.empty();
        if (!text.matches("(?i)^[a-z][a-z0-9+.-]*://.*")) {
            text = "https://" + text;
        }
        try {
            URI uri = new URI(text);
            String scheme = uri.getScheme();
            boolean webScheme = "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
            if (!webScheme || uri.getHost() == null || uri.getHost().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(text);
        } catch (java.net.URISyntaxException e) {
            return Optional.empty();
        }
    }

    // ==================== internos ====================

    private static void loadDefaults() {
        try (InputStream in = AppConfig.class.getResourceAsStream(DEFAULTS_RESOURCE)) {
            if (in != null) {
                DEFAULTS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Não foi possível ler config.properties", e);
        }
    }

    private static void loadUser() {
        USER.clear();
        if (Files.notExists(userFile)) return;
        try (Reader reader = Files.newBufferedReader(userFile, StandardCharsets.UTF_8)) {
            USER.load(reader);
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Não foi possível ler " + userFile, e);
        }
    }

    /** Para testes: aponta para outro arquivo de usuário e recarrega. */
    static synchronized void useUserFile(Path file) {
        userFile = file;
        loadUser();
    }

    private static String escapeKey(String s) {
        return s.replace("\\", "\\\\").replace(" ", "\\ ").replace("=", "\\=").replace(":", "\\:");
    }

    private static String escapeValue(String s) {
        return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r");
    }
}
