package com.sgr.utilitytools_v1.documents;

import java.io.IOException;
import java.util.List;

/**
 * Persistência dos <b>metadados</b> dos documentos (os arquivos ficam em {@link DocumentStorage}).
 *
 * <p>Hoje a única implementação é {@link LocalDocumentRepository} (arquivo local). Para integrar o MongoDB
 * basta criar um {@code MongoDocumentRepository implements DocumentRepository} (uma collection "documents",
 * um documento por {@link Documents}) e trocar a implementação em {@link DocumentsService#getInstance()}.
 * Controller, filtros e armazenamento não precisam mudar.
 */
public interface DocumentRepository {

    List<Documents> findAll() throws IOException;

    /** Insere ou substitui (pelo id). */
    void save(Documents document) throws IOException;

    void deleteById(String id) throws IOException;
}
