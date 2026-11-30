package com.sgr.utilitytools_v1.quicknotes;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de persistência das Notas Rápidas.
 * Implementado localmente via LocalQuickNotesStore e preparado para MongoDB.
 */
public interface QuickNotesRepository {

    List<QuickNote> findAll() throws IOException;

    Optional<QuickNote> findById(String id) throws IOException;

    QuickNote save(QuickNote note) throws IOException;

    boolean deleteById(String id) throws IOException;
}