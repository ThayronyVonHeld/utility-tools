package com.sgr.utilitytools_v1.phonescontacts;

/** Contato/ramal de uma praça. */
public class PhonesContacts {

    private final String nome;
    private final String telefone;
    private final String praca;

    public PhonesContacts(String nome, String telefone, String praca) {
        this.nome = nome;
        this.telefone = telefone;
        this.praca = praca;
    }

    public String getNome() {
        return nome;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getPraca() {
        return praca;
    }

    /** Usado pela ListView. */
    @Override
    public String toString() {
        return nome + " - " + telefone;
    }
}
