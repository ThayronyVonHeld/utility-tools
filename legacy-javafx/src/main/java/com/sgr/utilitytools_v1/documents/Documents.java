package com.sgr.utilitytools_v1.documents;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

public class Documents {

    private static final DateTimeFormatter DISPLAY_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private String id;
    private String nomeOriginal;
    private String nomeArquivoArmazenado;
    private String caminhoArquivo;
    private DocumentType extensao;
    private long tamanho;
    private LocalDateTime dataInsercao;

    public Documents() {
    }

    public Documents(
            String id,
            String nomeOriginal,
            String nomeArquivoArmazenado,
            String caminhoArquivo,
            DocumentType extensao,
            long tamanho,
            LocalDateTime dataInsercao
    ) {
        this.id = Objects.requireNonNull(id, "id não pode ser nulo");
        this.nomeOriginal = Objects.requireNonNull(nomeOriginal, "nomeOriginal não pode ser nulo");
        this.nomeArquivoArmazenado = Objects.requireNonNull(nomeArquivoArmazenado, "nomeArquivoArmazenado não pode ser nulo");
        this.caminhoArquivo = Objects.requireNonNull(caminhoArquivo, "caminhoArquivo não pode ser nulo");
        this.extensao = Objects.requireNonNull(extensao, "extensao não pode ser nula");
        this.tamanho = tamanho;
        this.dataInsercao = Objects.requireNonNull(dataInsercao, "dataInsercao não pode ser nula");
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNomeOriginal() {
        return nomeOriginal;
    }

    public void setNomeOriginal(String nomeOriginal) {
        this.nomeOriginal = nomeOriginal;
    }

    public String getNomeArquivoArmazenado() {
        return nomeArquivoArmazenado;
    }

    public void setNomeArquivoArmazenado(String nomeArquivoArmazenado) {
        this.nomeArquivoArmazenado = nomeArquivoArmazenado;
    }

    public String getCaminhoArquivo() {
        return caminhoArquivo;
    }

    public void setCaminhoArquivo(String caminhoArquivo) {
        this.caminhoArquivo = caminhoArquivo;
    }

    public DocumentType getExtensao() {
        return extensao;
    }

    public void setExtensao(DocumentType extensao) {
        this.extensao = extensao;
    }

    public long getTamanho() {
        return tamanho;
    }

    public void setTamanho(long tamanho) {
        this.tamanho = tamanho;
    }

    public LocalDateTime getDataInsercao() {
        return dataInsercao;
    }

    public void setDataInsercao(LocalDateTime dataInsercao) {
        this.dataInsercao = dataInsercao;
    }

    public String getFormattedDate() {
        return dataInsercao != null ? dataInsercao.format(DISPLAY_DATE_FORMAT) : "-";
    }

    public String getFormattedSize() {
        if (tamanho < 1024) {
            return tamanho + " B";
        }
        double kb = tamanho / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.forLanguageTag("pt-BR"), "%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024) {
            return String.format(Locale.forLanguageTag("pt-BR"), "%.1f MB", mb);
        }
        double gb = mb / 1024.0;
        return String.format(Locale.forLanguageTag("pt-BR"), "%.2f GB", gb);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Documents that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}