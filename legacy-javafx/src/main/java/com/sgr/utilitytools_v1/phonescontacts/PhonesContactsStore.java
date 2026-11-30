package com.sgr.utilitytools_v1.phonescontacts;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Persistência dos contatos em arquivo de texto (uma linha por contato, campos separados por TAB):
 * praça, nome, telefone — os três em base64, para aceitar qualquer caractere.
 * Linhas inválidas são ignoradas para um arquivo ruim não impedir o app de abrir.
 */
public final class PhonesContactsStore {

    private static final System.Logger LOG = System.getLogger(PhonesContactsStore.class.getName());

    private final Path file;

    public PhonesContactsStore(Path file) {
        this.file = file;
    }

    public static Path defaultPath() {
        return Path.of(System.getProperty("user.home"), ".utilitytools", "contacts.tsv");
    }

    public List<PhonesContacts> load() throws IOException {
        List<PhonesContacts> contacts = new ArrayList<>();
        if (!Files.exists(file)) {
            return contacts;
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            try {
                contacts.add(parse(line));
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Linha de contato ignorada: " + line, e);
            }
        }
        return contacts;
    }

    public void save(List<PhonesContacts> contacts) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (PhonesContacts c : contacts) {
            sb.append(format(c)).append('\n');
        }

        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path tmp = Files.createTempFile(parent, "contacts", ".tmp");
        try {
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static String b64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String unb64(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private static String format(PhonesContacts c) {
        return String.join("\t", b64(c.getPraca()), b64(c.getNome()), b64(c.getTelefone()));
    }

    private static PhonesContacts parse(String line) {
        String[] f = line.split("\t", -1);
        if (f.length != 3) {
            throw new IllegalArgumentException("número de campos inválido: " + f.length);
        }
        return new PhonesContacts(unb64(f[1]), unb64(f[2]), unb64(f[0]));
    }
}
