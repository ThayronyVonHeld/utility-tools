package com.sgr.utilitytools_v1.phonescontacts;

import java.io.IOException;
import java.util.List;

/** Acesso aos contatos salvos. Os dados vivem em disco, então sobrevivem à troca de tela e ao fechar o app. */
public class PhonesContactsService {

    private static PhonesContactsService instance;

    private final PhonesContactsStore store;

    public PhonesContactsService(PhonesContactsStore store) {
        this.store = store;
    }

    public static synchronized PhonesContactsService getInstance() {
        if (instance == null) {
            instance = new PhonesContactsService(new PhonesContactsStore(PhonesContactsStore.defaultPath()));
        }
        return instance;
    }

    public List<PhonesContacts> load() throws IOException {
        return store.load();
    }

    /** Grava a lista completa (substitui o que estava salvo). */
    public synchronized void save(List<PhonesContacts> contacts) throws IOException {
        store.save(contacts);
    }
}
