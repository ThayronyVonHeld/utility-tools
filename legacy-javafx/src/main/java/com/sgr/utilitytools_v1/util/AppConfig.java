package com.sgr.utilitytools_v1.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Lê configurações externas do arquivo config.properties (pacote app).
 * Evita deixar URLs e outros valores fixos dentro do código.
 */
public final class AppConfig {

    public static final String INTRANET_URL = "intranet.url";
    public static final String TIMESHEET_URL = "timesheet.url";

    private static final System.Logger LOG = System.getLogger(AppConfig.class.getName());
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = AppConfig.class.getResourceAsStream("/com/sgr/utilitytools_v1/app/config.properties")) {
            if (in != null) {
                PROPS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Não foi possível ler config.properties", e);
        }
    }

    private AppConfig() {}

    /** Retorna o valor configurado, ou string vazia se não existir. */
    public static String get(String key) {
        return PROPS.getProperty(key, "").trim();
    }
}
