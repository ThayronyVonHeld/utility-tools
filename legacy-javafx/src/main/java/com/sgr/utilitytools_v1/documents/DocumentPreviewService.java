package com.sgr.utilitytools_v1.documents;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Gera miniaturas (1ª página de PDF) com cache em disco e trechos visuais
 * da primeira página/slide para TXT, DOCX e PPTX de forma assíncrona.
 */
public class DocumentPreviewService {

    public record PreviewData(Image thumbnail, String textSnippet) {
        public boolean hasThumbnail() {
            return thumbnail != null && !thumbnail.isError();
        }

        public boolean hasSnippet() {
            return textSnippet != null && !textSnippet.isBlank();
        }
    }

    private static final int THUMBNAIL_MAX_WIDTH = 260;
    private static final int MAX_SNIPPET_CHARS = 220;
    private static final Pattern DOCX_TEXT_TAG = Pattern.compile("<w:t[^>]*>([^<]+)</w:t>");
    private static final Pattern PPTX_TEXT_TAG = Pattern.compile("<a:t>([^<]+)</a:t>");

    private final Path previewsDirectory;
    private final ExecutorService executor;

    public DocumentPreviewService(Path previewsDirectory) {
        this.previewsDirectory = previewsDirectory;
        this.executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "doc-preview-worker");
            thread.setDaemon(true);
            return thread;
        });
    }

    public CompletableFuture<PreviewData> loadPreviewAsync(Documents doc, Path resolvedFilePath) {
        return CompletableFuture.supplyAsync(() -> generatePreview(doc, resolvedFilePath), executor);
    }

    public PreviewData generatePreview(Documents doc, Path filePath) {
        if (filePath == null || Files.notExists(filePath)) {
            return new PreviewData(null, null);
        }

        return switch (doc.getExtensao()) {
            case PDF -> new PreviewData(loadOrRenderPdfThumbnail(doc.getId(), filePath), null);
            case TXT -> new PreviewData(null, extractTxtSnippet(filePath));
            case DOCX -> new PreviewData(null, extractXmlZipSnippet(filePath, "word/document.xml", DOCX_TEXT_TAG));
            case PPTX -> new PreviewData(null, extractXmlZipSnippet(filePath, "ppt/slides/slide1.xml", PPTX_TEXT_TAG));
        };
    }

    public void deleteCachedPreview(String documentId) {
        try {
            Files.deleteIfExists(previewsDirectory.resolve(documentId + ".png"));
        } catch (IOException ignored) {
        }
    }

    private Image loadOrRenderPdfThumbnail(String documentId, Path pdfPath) {
        try {
            Files.createDirectories(previewsDirectory);
            Path cachedPng = previewsDirectory.resolve(documentId + ".png");

            if (Files.exists(cachedPng)) {
                return new Image(cachedPng.toUri().toString(), true);
            }

            try (PDDocument pdDocument = Loader.loadPDF(pdfPath.toFile())) {
                if (pdDocument.getNumberOfPages() == 0) {
                    return null;
                }
                PDFRenderer renderer = new PDFRenderer(pdDocument);
                BufferedImage rawImage = renderer.renderImageWithDPI(0, 72f, ImageType.RGB);
                BufferedImage scaled = scaleDown(rawImage, THUMBNAIL_MAX_WIDTH);
                ImageIO.write(scaled, "png", cachedPng.toFile());
                return SwingFXUtils.toFXImage(scaled, null);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private BufferedImage scaleDown(BufferedImage source, int maxWidth) {
        if (source.getWidth() <= maxWidth) {
            return source;
        }
        double ratio = (double) maxWidth / source.getWidth();
        int targetHeight = Math.max(1, (int) Math.round(source.getHeight() * ratio));
        BufferedImage resized = new BufferedImage(maxWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = resized.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(source, 0, 0, maxWidth, targetHeight, null);
        g2d.dispose();
        return resized;
    }

    private String extractTxtSnippet(Path txtPath) {
        try {
            byte[] bytes = Files.readAllBytes(txtPath);
            int limit = Math.min(bytes.length, 2048);
            String raw;
            try {
                raw = new String(bytes, 0, limit, StandardCharsets.UTF_8);
            } catch (Exception e) {
                raw = new String(bytes, 0, limit, StandardCharsets.ISO_8859_1);
            }
            return compactSnippet(raw);
        } catch (MalformedInputException e) {
            try {
                String raw = Files.readString(txtPath, StandardCharsets.ISO_8859_1);
                return compactSnippet(raw);
            } catch (IOException ignored) {
                return null;
            }
        } catch (IOException e) {
            return null;
        }
    }

    private String extractXmlZipSnippet(Path archivePath, String entryName, Pattern textPattern) {
        try (ZipFile zipFile = new ZipFile(archivePath.toFile())) {
            ZipEntry entry = zipFile.getEntry(entryName);
            if (entry == null) {
                return null;
            }
            try (InputStream is = zipFile.getInputStream(entry)) {
                String xml = new String(is.readNBytes(65536), StandardCharsets.UTF_8);
                Matcher matcher = textPattern.matcher(xml);
                StringBuilder collected = new StringBuilder();
                while (matcher.find() && collected.length() < MAX_SNIPPET_CHARS * 2) {
                    String piece = decodeBasicXmlEntities(matcher.group(1)).trim();
                    if (!piece.isEmpty()) {
                        if (!collected.isEmpty()) {
                            collected.append(' ');
                        }
                        collected.append(piece);
                    }
                }
                return compactSnippet(collected.toString());
            }
        } catch (Exception e) {
            return null;
        }
    }

    private String compactSnippet(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.replaceAll("\\r\\n?", "\n")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
        if (normalized.length() <= MAX_SNIPPET_CHARS) {
            return normalized;
        }
        return normalized.substring(0, MAX_SNIPPET_CHARS).trim() + "...";
    }

    private String decodeBasicXmlEntities(String input) {
        return input.replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'");
    }
}