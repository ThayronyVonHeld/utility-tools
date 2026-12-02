package com.sgr.utilitytools_v1.passwordsafe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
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

    // ---------- formato v2 (iterações no cabeçalho) e compatibilidade com v1 ----------

    @Test
    void newFilesUseV2HeaderWithIterationCount() throws Exception {
        Path file = dir.resolve("vault.dat");
        new VaultStore(file, 150_000).save(List.of(new PasswordSafe("a", "b")), "mestra-123".toCharArray());

        byte[] bytes = Files.readAllBytes(file);
        assertEquals("UTV2", new String(bytes, 0, 4, StandardCharsets.US_ASCII));
        assertEquals(150_000, ByteBuffer.wrap(bytes, 4, 4).getInt());

        // quem abre não precisa saber as iterações de antemão: elas vêm do arquivo
        List<PasswordSafe> loaded = new VaultStore(file, 100_000).load("mestra-123".toCharArray());
        assertEquals("b", loaded.get(0).getPassword());
    }

    @Test
    void tamperedIterationCountIsRejected() throws Exception {
        Path file = dir.resolve("vault.dat");
        VaultStore store = new VaultStore(file, 100_000);
        store.save(List.of(new PasswordSafe("a", "b")), "mestra-123".toCharArray());

        byte[] bytes = Files.readAllBytes(file);
        ByteBuffer.wrap(bytes, 4, 4).putInt(100_001); // plausível, mas não é o que foi gravado
        Files.write(file, bytes);
        assertThrows(VaultStore.InvalidMasterPasswordException.class, () -> store.load("mestra-123".toCharArray()));

        ByteBuffer.wrap(bytes, 4, 4).putInt(Integer.MAX_VALUE); // absurdo: nem tenta derivar a chave
        Files.write(file, bytes);
        assertThrows(java.io.IOException.class, () -> store.load("mestra-123".toCharArray()));
    }

    @Test
    void legacyV1VaultsStillOpenAndUpgradeToV2OnNextSave() throws Exception {
        Path file = dir.resolve("vault.dat");
        char[] master = "mestra-123".toCharArray();
        writeLegacyV1(file, master, "bm9tZQ==:c2VuaGE=\n"); // "nome:senha" em base64

        VaultStore store = new VaultStore(file, 100_000);
        List<PasswordSafe> loaded = store.load(master);
        assertEquals("nome", loaded.get(0).getName());
        assertEquals("senha", loaded.get(0).getPassword());

        store.save(loaded, master);
        assertEquals("UTV2", new String(Files.readAllBytes(file), 0, 4, StandardCharsets.US_ASCII));
        assertEquals("senha", store.load(master).get(0).getPassword());
    }

    /** Reproduz exatamente o formato antigo: UTV1 | salt | iv | GCM (AAD = "UTV1"), PBKDF2 com 210 000 iterações. */
    private static void writeLegacyV1(Path file, char[] master, String plain) throws Exception {
        byte[] magic = "UTV1".getBytes(StandardCharsets.US_ASCII);
        byte[] salt = new byte[16];
        byte[] iv = new byte[12];
        new java.security.SecureRandom().nextBytes(salt);
        new java.security.SecureRandom().nextBytes(iv);

        byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec(master, salt, 210_000, 256)).getEncoded();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        cipher.updateAAD(magic);
        byte[] ct = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));

        Files.write(file, ByteBuffer.allocate(magic.length + 16 + 12 + ct.length)
                .put(magic).put(salt).put(iv).put(ct).array());
    }
}
