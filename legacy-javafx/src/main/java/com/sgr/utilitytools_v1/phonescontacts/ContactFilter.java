package com.sgr.utilitytools_v1.phonescontacts;

import java.text.Normalizer;
import java.util.Locale;

/** Regra de busca de contatos: ignora acentos/maiúsculas e aceita números parciais do telefone. */
public final class ContactFilter {

    private ContactFilter() {}

    static String normalize(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    public static boolean matches(PhonesContacts contact, String query) {
        String q = normalize(query);
        if (q.isEmpty()) return true;

        if (normalize(contact.getNome()).contains(q)) return true;

        // Só compara telefone se a busca tiver dígitos (senão "" casaria com tudo).
        String digitsQuery = q.replaceAll("\\D", "");
        return !digitsQuery.isEmpty()
                && contact.getTelefone().replaceAll("\\D", "").contains(digitsQuery);
    }
}
