package com.sgr.utilitytools_v1.documents;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/** Renderiza a primeira página de um PDF (Apache PDFBox). Isolado aqui para o resto não depender da biblioteca. */
final class PdfPreviewRenderer {

    private PdfPreviewRenderer() {}

    static BufferedImage firstPage(Path pdf, int targetWidth) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            if (document.getNumberOfPages() == 0) {
                throw new IOException("PDF sem páginas");
            }
            float pageWidth = document.getPage(0).getCropBox().getWidth();
            float scale = pageWidth > 0 ? targetWidth / pageWidth : 1f;
            return new PDFRenderer(document).renderImage(0, scale);
        }
    }
}
