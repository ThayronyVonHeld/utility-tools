package com.sgr.utilitytools_v1.documents;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class DocumentsService {

    private final DocumentRepository repository;
    private final Path filesDirectory;
    private final DocumentPreviewService previewService;

    public DocumentsService() {
        this(new LocalDocumentStore());
    }

    public DocumentsService(LocalDocumentStore localStore) {
        this(localStore, localStore.getFilesDirectory(), new DocumentPreviewService(localStore.getPreviewsDirectory()));
    }

    public DocumentsService(
            DocumentRepository repository,
            Path filesDirectory,
            DocumentPreviewService previewService
    ) {
        this.repository = repository;
        this.filesDirectory = filesDirectory;
        this.previewService = previewService;
    }

    /**
     * Valida o formato, copia o arquivo para a pasta da aplicação com nome único
     * e salva os metadados no repositório.
     */
    public Documents importDocument(Path sourceFile) throws IOException {
        if (sourceFile == null || Files.notExists(sourceFile) || !Files.isRegularFile(sourceFile)) {
            throw new IOException("O arquivo selecionado não existe ou é inválido.");
        }

        String originalName = sourceFile.getFileName().toString();
        DocumentType type = DocumentType.fromFileName(originalName)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Formato não suportado: " + originalName + ". Use PDF, DOCX, PPTX ou TXT."
                ));

        Files.createDirectories(filesDirectory);

        String id = UUID.randomUUID().toString();
        String sanitizedBase = sanitizeFileName(originalName);
        String storedFileName = id + "_" + sanitizedBase;
        Path targetPath = filesDirectory.resolve(storedFileName).toAbsolutePath().normalize();

        Files.copy(sourceFile, targetPath, StandardCopyOption.REPLACE_EXISTING);
        long fileSize = Files.size(targetPath);

        Documents document = new Documents(
                id,
                originalName,
                storedFileName,
                targetPath.toString(),
                type,
                fileSize,
                LocalDateTime.now()
        );

        return repository.save(document);
    }

    public List<Documents> listAll() throws IOException {
        return repository.findAll();
    }

    public List<Documents> queryDocuments(
            String searchQuery,
            DocumentType formatFilter,
            DocumentFilter.DatePreset datePreset,
            LocalDate customStartDate,
            LocalDate customEndDate,
            DocumentFilter.SortOption sortOption
    ) throws IOException {
        return DocumentFilter.filterAndSort(
                repository.findAll(),
                searchQuery,
                formatFilter,
                datePreset,
                customStartDate,
                customEndDate,
                sortOption
        );
    }

    public void removeDocument(Documents document) throws IOException {
        if (document == null) {
            return;
        }
        Path storedPath = resolveDocumentPath(document);
        Files.deleteIfExists(storedPath);
        previewService.deleteCachedPreview(document.getId());
        repository.deleteById(document.getId());
    }

    public void openWithSystemDefault(Documents document) throws IOException {
        Path filePath = resolveDocumentPath(document);
        if (Files.notExists(filePath)) {
            throw new IOException("Arquivo físico não encontrado em: " + filePath);
        }

        File file = filePath.toFile();
        if (Desktop.isDesktopSupported()) {
            Desktop desktop = Desktop.getDesktop();
            if (desktop.isSupported(Desktop.Action.OPEN)) {
                desktop.open(file);
                return;
            }
        }

        // Fallback multiplataforma caso Desktop.Action.OPEN não esteja disponível
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        ProcessBuilder pb;
        if (os.contains("win")) {
            pb = new ProcessBuilder("cmd", "/c", "start", "\"\"", file.getAbsolutePath());
        } else if (os.contains("mac")) {
            pb = new ProcessBuilder("open", file.getAbsolutePath());
        } else {
            pb = new ProcessBuilder("xdg-open", file.getAbsolutePath());
        }
        pb.start();
    }

    public CompletableFuture<DocumentPreviewService.PreviewData> loadPreviewAsync(Documents document) {
        return previewService.loadPreviewAsync(document, resolveDocumentPath(document));
    }

    public Path resolveDocumentPath(Documents document) {
        if (document.getCaminhoArquivo() != null && !document.getCaminhoArquivo().isBlank()) {
            Path stored = Paths.get(document.getCaminhoArquivo());
            if (Files.exists(stored)) {
                return stored;
            }
        }
        return filesDirectory.resolve(document.getNomeArquivoArmazenado());
    }

    private String sanitizeFileName(String originalName) {
        return originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
