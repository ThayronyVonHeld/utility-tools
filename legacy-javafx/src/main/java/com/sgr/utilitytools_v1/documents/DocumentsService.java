package com.sgr.utilitytools_v1.documents;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Regras da biblioteca de documentos: cadastrar (copiando o arquivo para a pasta da aplicação),
 * listar, remover e localizar o arquivo guardado.
 * Os metadados passam por um {@link DocumentRepository}, então trocar o armazenamento local pelo MongoDB
 * é só instanciar outro repositório.
 */
public class DocumentsService {

    private static final System.Logger LOG = System.getLogger(DocumentsService.class.getName());

    private static DocumentsService instance;

    private final DocumentRepository repository;
    private final DocumentStorage storage;

    public DocumentsService(DocumentRepository repository, DocumentStorage storage) {
        this.repository = repository;
        this.storage = storage;
    }

    public static synchronized DocumentsService getInstance() {
        if (instance == null) {
            instance = new DocumentsService(
                    new LocalDocumentRepository(LocalDocumentRepository.defaultPath()),
                    new DocumentStorage(DocumentStorage.defaultRoot()));
        }
        return instance;
    }

    public DocumentStorage getStorage() {
        return storage;
    }

    public List<Documents> list() throws IOException {
        return repository.findAll();
    }

    /**
     * Copia o arquivo para a pasta da aplicação e registra os metadados.
     *
     * @throws IllegalArgumentException se o arquivo não existir ou o formato não for suportado
     * @throws IOException              se a cópia ou o registro falharem (nada fica pela metade)
     */
    public Documents add(Path source) throws IOException {
        if (source == null || !Files.isRegularFile(source)) {
            throw new IllegalArgumentException("Arquivo não encontrado: " + source);
        }
        String originalName = source.getFileName().toString();
        DocumentFormat format = DocumentFormat.fromFileName(originalName)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Formato não suportado: " + originalName + " (use PDF, DOCX, PPTX ou TXT)"));

        String id = UUID.randomUUID().toString();
        String storedName = id + "." + format.extension();

        Path stored = storage.copyIn(source, storedName);
        try {
            Documents doc = new Documents(id, originalName, storedName, stored.toString(),
                    format.extension(), Files.size(stored), Instant.now());
            repository.save(doc);
            return doc;
        } catch (IOException | RuntimeException e) {
            // Não deixa uma cópia órfã (sem metadados) na pasta da aplicação.
            try {
                storage.deleteFile(storedName);
            } catch (IOException cleanupError) {
                LOG.log(System.Logger.Level.WARNING, "Não foi possível limpar " + storedName, cleanupError);
            }
            throw e;
        }
    }

    /** Remove o registro e apaga a cópia (e a miniatura). Falhas ao apagar arquivos viram aviso no log. */
    public void remove(Documents doc) throws IOException {
        repository.deleteById(doc.getId());
        try {
            storage.deleteFile(doc.getStoredName());
            storage.deleteThumbnail(doc.getId());
        } catch (IOException | RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Arquivo de " + doc.getOriginalName() + " não pôde ser apagado", e);
        }
    }

    /** Localização atual do arquivo (derivada do nome armazenado, então sobrevive à mudança de pasta do usuário). */
    public Path fileOf(Documents doc) {
        return storage.resolve(doc.getStoredName());
    }
}
