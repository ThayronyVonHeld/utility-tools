package com.sgr.utilitytools_v1.documents;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de persistência de metadados dos documentos.
 * Atualmente implementado via armazenamento local em JSON (LocalDocumentStore)
 * e pronto para migração futura para MongoDB (ex.: MongoDocumentRepository).
 */
public interface DocumentRepository {

    List<Documents> findAll() throws IOException;

    Optional<Documents> findById(String id) throws IOException;

    Documents save(Documents document) throws IOException;

    boolean deleteById(String id) throws IOException;
}