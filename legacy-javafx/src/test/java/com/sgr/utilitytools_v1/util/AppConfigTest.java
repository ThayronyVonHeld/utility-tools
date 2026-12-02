package com.sgr.utilitytools_v1.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {

    @TempDir
    Path dir;

    @Test
    void keysAreKeysNotUrls() {
        assertEquals("intranet.url", AppConfig.INTRANET_URL);
        assertEquals("timesheet.url", AppConfig.TIMESHEET_URL);
    }

    @Test
    void userValueOverridesDefaultAndPersists() throws Exception {
        Path file = dir.resolve("config.properties");
        AppConfig.useUserFile(file);

        AppConfig.setUserValue("intranet.url", "https://intranet.exemplo.com/a?b=1&c=2");
        assertEquals("https://intranet.exemplo.com/a?b=1&c=2", AppConfig.get("intranet.url"));

        AppConfig.useUserFile(file); // recarrega do disco
        assertEquals("https://intranet.exemplo.com/a?b=1&c=2", AppConfig.get("intranet.url"));
    }

    @Test
    void unknownKeyIsEmpty() {
        AppConfig.useUserFile(dir.resolve("vazio.properties"));
        assertEquals("", AppConfig.get("nao.existe"));
    }

    @Test
    void normalizesAndValidatesWebAddresses() {
        assertEquals("https://intranet.empresa.com", AppConfig.normalizeHttpUrl(" intranet.empresa.com ").orElseThrow());
        assertEquals("http://10.0.0.5:8080/ponto", AppConfig.normalizeHttpUrl("http://10.0.0.5:8080/ponto").orElseThrow());
        assertTrue(AppConfig.normalizeHttpUrl("").isEmpty());
        assertTrue(AppConfig.normalizeHttpUrl("ftp://servidor/arquivo").isEmpty());
        assertTrue(AppConfig.normalizeHttpUrl("duas palavras").isEmpty());
        assertTrue(AppConfig.normalizeHttpUrl(null).isEmpty());
    }
}
