package com.sgr.utilitytools_v1.passwordsafe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VaultStoreTest {

    @TempDir
    Path dir;

    @Test
    void roundTripKeepsEntries() throws Exception {
        VaultStore store = new VaultStore(dir.resolve("vault.dat"));
        assertFalse(store.exists());

        store.save(List.of(new PasswordSafe("email: trabalho", "s3nh@:com:dois-pontos"),
                new PasswordSafe("açaí", "çñü")), "mestra-123".toCharArray());

        assertTrue(store.exists());
        List<PasswordSafe> loaded = store.load("mestra-123".toCharArray());
        assertEquals(2, loaded.size());
        assertEquals("email: trabalho", loaded.get(0).getName());
        assertEquals("s3nh@:com:dois-pontos", loaded.get(0).getPassword());
        assertEquals("açaí", loaded.get(1).getName());
        assertEquals("çñü", loaded.get(1).getPassword());
    }

    @Test
    void wrongMasterPasswordIsRejected() throws Exception {
        VaultStore store = new VaultStore(dir.resolve("vault.dat"));
        store.save(List.of(new PasswordSafe("a", "b")), "correta-123".toCharArray());

        assertThrows(VaultStore.InvalidMasterPasswordException.class,
                () -> store.load("errada-123".toCharArray()));
    }

    @Test
    void fileDoesNotContainPlainText() throws Exception {
        Path file = dir.resolve("vault.dat");
        new VaultStore(file).save(List.of(new PasswordSafe("segredo-nome", "segredo-senha")),
                "mestra-123".toCharArray());

        String raw = new String(Files.readAllBytes(file), java.nio.charset.StandardCharsets.ISO_8859_1);
        assertFalse(raw.contains("segredo-nome"));
        assertFalse(raw.contains("segredo-senha"));
    }

    @Test
    void tamperedFileIsRejected() throws Exception {
        Path file = dir.resolve("vault.dat");
        VaultStore store = new VaultStore(file);
        store.save(List.of(new PasswordSafe("a", "b")), "mestra-123".toCharArray());

        byte[] bytes = Files.readAllBytes(file);
        bytes[bytes.length - 1] ^= 0x01;
        Files.write(file, bytes);

        assertThrows(VaultStore.InvalidMasterPasswordException.class,
                () -> store.load("mestra-123".toCharArray()));
    }

    @Test
    void garbageFileIsReportedAsCorrupted() throws Exception {
        Path file = dir.resolve("vault.dat");
        Files.write(file, new byte[] {1, 2, 3});

        assertThrows(java.io.IOException.class, () -> new VaultStore(file).load("x".toCharArray()));
    }
}
