package com.sgr.utilitytools_v1.passwordsafe;

import com.sgr.utilitytools_v1.util.AppPaths;
import com.sgr.utilitytools_v1.util.AtomicFiles;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

/**
 * Armazenamento criptografado do cofre de senhas.
 *
 * <p>Formato atual (v2): "UTV2" | iterações PBKDF2 (4 bytes) | salt(16) | iv(12) | AES-256-GCM(conteúdo).
 * O número de iterações vai no cabeçalho (e é autenticado pelo GCM), então dá para aumentá-lo no futuro sem
 * quebrar cofres já gravados. O formato antigo (v1, "UTV1", sempre 210 000 iterações) ainda é lido e passa
 * para o v2 na próxima gravação.
 *
 * <p>A chave é derivada da senha mestra com PBKDF2-HMAC-SHA256. A senha mestra nunca é gravada:
 * se estiver errada, a autenticação do GCM falha e o arquivo não abre. Cada gravação usa novo salt e novo IV.
 */
public final class VaultStore {

    /** Senha mestra incorreta (ou arquivo adulterado). */
    public static class InvalidMasterPasswordException extends GeneralSecurityException {
        public InvalidMasterPasswordException() {
            super("Senha mestra incorreta");
        }
    }

    private static final byte[] MAGIC_V1 = {'U', 'T', 'V', '1'};
    private static final byte[] MAGIC_V2 = {'U', 'T', 'V', '2'};
    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_BITS = 256;
    private static final int LEGACY_ITERATIONS = 210_000;
    /** Recomendação OWASP (2023) para PBKDF2-HMAC-SHA256. */
    static final int DEFAULT_ITERATIONS = 600_000;
    private static final int MIN_ITERATIONS = 100_000;
    private static final int MAX_ITERATIONS = 10_000_000; // evita travar o app com um arquivo adulterado
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int iterationsForSave;

    private final Path file;

    public VaultStore(Path file) {
        this(file, DEFAULT_ITERATIONS);
    }

    /** Permite escolher as iterações (testes usam um valor baixo para rodar rápido). */
    VaultStore(Path file, int iterationsForSave) {
        this.file = file;
        this.iterationsForSave = iterationsForSave;
    }

    public static Path defaultPath() {
        return AppPaths.resolve("vault.dat");
    }

    public boolean exists() {
        return Files.exists(file);
    }

    public List<PasswordSafe> load(char[] master) throws IOException, GeneralSecurityException {
        byte[] data = Files.readAllBytes(file);
        if (data.length < MAGIC_V2.length) {
            throw new IOException("Arquivo do cofre inválido ou corrompido.");
        }

        byte[] magic = Arrays.copyOfRange(data, 0, MAGIC_V2.length);
        int iterations;
        int offset = MAGIC_V2.length;
        byte[] aad;
        if (Arrays.equals(magic, MAGIC_V2)) {
            if (data.length < offset + 4) {
                throw new IOException("Arquivo do cofre inválido ou corrompido.");
            }
            iterations = ByteBuffer.wrap(data, offset, 4).getInt();
            if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) {
                throw new IOException("Arquivo do cofre inválido ou corrompido.");
            }
            offset += 4;
            aad = Arrays.copyOfRange(data, 0, offset); // magic + iterações
        } else if (Arrays.equals(magic, MAGIC_V1)) {
            iterations = LEGACY_ITERATIONS;
            aad = MAGIC_V1;
        } else {
            throw new IOException("Arquivo do cofre inválido ou corrompido.");
        }

        int header = offset + SALT_LEN + IV_LEN;
        if (data.length < header + TAG_BITS / 8) {
            throw new IOException("Arquivo do cofre inválido ou corrompido.");
        }
        byte[] salt = Arrays.copyOfRange(data, offset, offset + SALT_LEN);
        byte[] iv = Arrays.copyOfRange(data, offset + SALT_LEN, header);
        byte[] cipherText = Arrays.copyOfRange(data, header, data.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(master, salt, iterations), new GCMParameterSpec(TAG_BITS, iv));
        cipher.updateAAD(aad);

        byte[] plain;
        try {
            plain = cipher.doFinal(cipherText);
        } catch (AEADBadTagException e) {
            throw new InvalidMasterPasswordException();
        }
        try {
            return parse(plain);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    public void save(List<PasswordSafe> entries, char[] master) throws IOException, GeneralSecurityException {
        byte[] salt = randomBytes(SALT_LEN);
        byte[] iv = randomBytes(IV_LEN);
        byte[] aad = ByteBuffer.allocate(MAGIC_V2.length + 4).put(MAGIC_V2).putInt(iterationsForSave).array();

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(master, salt, iterationsForSave), new GCMParameterSpec(TAG_BITS, iv));
        cipher.updateAAD(aad);

        byte[] plain = serialize(entries);
        byte[] cipherText;
        try {
            cipherText = cipher.doFinal(plain);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }

        byte[] out = ByteBuffer.allocate(aad.length + SALT_LEN + IV_LEN + cipherText.length)
                .put(aad).put(salt).put(iv).put(cipherText).array();

        AtomicFiles.writeBytes(file, out);

        try {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException | IOException ignored) {
            // Sistemas sem POSIX (ex.: Windows): mantém as permissões padrão do usuário.
        }
    }

    private static SecretKey deriveKey(char[] master, byte[] salt, int iterations) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(master, salt, iterations, KEY_BITS);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return new SecretKeySpec(key, "AES");
        } finally {
            spec.clearPassword();
        }
    }

    private static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        RANDOM.nextBytes(b);
        return b;
    }

    // Uma entrada por linha: base64(nome):base64(senha). Base64 não contém ':' nem quebras de linha.
    private static byte[] serialize(List<PasswordSafe> entries) {
        Base64.Encoder enc = Base64.getEncoder();
        StringBuilder sb = new StringBuilder();
        for (PasswordSafe e : entries) {
            sb.append(enc.encodeToString(e.getName().getBytes(StandardCharsets.UTF_8)))
              .append(':')
              .append(enc.encodeToString(e.getPassword().getBytes(StandardCharsets.UTF_8)))
              .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static List<PasswordSafe> parse(byte[] plain) throws IOException {
        Base64.Decoder dec = Base64.getDecoder();
        List<PasswordSafe> list = new ArrayList<>();
        for (String line : new String(plain, StandardCharsets.UTF_8).split("\n")) {
            if (line.isBlank()) continue;
            String[] parts = line.split(":", -1);
            if (parts.length != 2) {
                throw new IOException("Conteúdo do cofre corrompido.");
            }
            try {
                list.add(new PasswordSafe(
                        new String(dec.decode(parts[0]), StandardCharsets.UTF_8),
                        new String(dec.decode(parts[1]), StandardCharsets.UTF_8)));
            } catch (IllegalArgumentException e) {
                throw new IOException("Conteúdo do cofre corrompido.", e);
            }
        }
        return list;
    }
}
