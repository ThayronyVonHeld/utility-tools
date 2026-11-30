package com.sgr.utilitytools_v1.documents;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Gera (e guarda em cache, em PNG) a miniatura de cada documento:
 * <ul>
 *   <li>PDF: primeira página renderizada;</li>
 *   <li>PPTX/DOCX: miniatura embutida no arquivo ({@code docProps/thumbnail.*}) quando existir;
 *       senão uma "página" desenhada com o texto do primeiro slide / início do documento;</li>
 *   <li>TXT: uma "página" com as primeiras linhas.</li>
 * </ul>
 * Se nada disso funcionar (arquivo protegido/corrompido), devolve vazio e a interface mostra um ícone do formato.
 * Não usa JavaFX: pode ser chamado de qualquer thread.
 */
public final class DocumentPreviewService {

    private static final System.Logger LOG = System.getLogger(DocumentPreviewService.class.getName());

    static final int WIDTH = 240;
    static final int HEIGHT = 320;

    private static final int MAX_XML_BYTES = 2 * 1024 * 1024;
    private static final int MAX_TEXT_BYTES = 16 * 1024;
    private static final int MAX_LINES = 60;

    private static final Pattern WORD_TEXT = Pattern.compile("<w:t(?:\\s[^>]*)?>([^<]*)</w:t>");
    private static final Pattern SLIDE_TEXT = Pattern.compile("<a:t(?:\\s[^>]*)?>([^<]*)</a:t>");
    private static final Pattern SLIDE_NAME = Pattern.compile("ppt/slides/slide(\\d+)\\.xml");

    private final DocumentStorage storage;

    public DocumentPreviewService(DocumentStorage storage) {
        this.storage = storage;
    }

    /** Caminho do PNG da miniatura (gerando-o se ainda não existir), ou vazio se não for possível gerar. */
    public Optional<Path> thumbnailFor(Documents doc) {
        DocumentFormat format = doc.getFormat();
        if (format == null) return Optional.empty();

        Path thumb = storage.thumbnailPath(doc.getId());
        if (Files.isRegularFile(thumb)) return Optional.of(thumb);

        Path source = storage.resolve(doc.getStoredName());
        if (!Files.isRegularFile(source)) return Optional.empty();

        try {
            BufferedImage image = render(source, format);
            if (image == null) return Optional.empty();
            Files.createDirectories(thumb.getParent());
            Path tmp = Files.createTempFile(thumb.getParent(), "thumb", ".tmp");
            try {
                if (!ImageIO.write(image, "png", tmp.toFile())) return Optional.empty();
                Files.move(tmp, thumb, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(tmp);
            }
            return Optional.of(thumb);
        } catch (IOException | RuntimeException | LinkageError e) { // LinkageError: PDFBox ausente no classpath
            LOG.log(System.Logger.Level.WARNING, "Sem miniatura para " + doc.getOriginalName(), e);
            return Optional.empty();
        }
    }

    /** Desenha a miniatura de um arquivo. Visível ao pacote para testes. */
    BufferedImage render(Path file, DocumentFormat format) throws IOException {
        return switch (format) {
            case PDF -> PdfPreviewRenderer.firstPage(file, WIDTH);
            case TXT -> textPage(readTextLines(file));
            case DOCX -> {
                BufferedImage embedded = embeddedThumbnail(file);
                yield embedded != null ? embedded : textPage(wordLines(file));
            }
            case PPTX -> {
                BufferedImage embedded = embeddedThumbnail(file);
                yield embedded != null ? embedded : textPage(slideLines(file));
            }
        };
    }

    // ---------- Office (zip) ----------

    private static BufferedImage embeddedThumbnail(Path file) {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            for (String name : new String[]{"docProps/thumbnail.jpeg", "docProps/thumbnail.jpg", "docProps/thumbnail.png"}) {
                ZipEntry entry = zip.getEntry(name);
                if (entry == null) continue;
                byte[] bytes = readLimited(zip, entry, MAX_XML_BYTES * 4);
                BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                if (img != null) return img;
            }
        } catch (IOException | RuntimeException e) {
            LOG.log(System.Logger.Level.DEBUG, "Miniatura embutida indisponível em " + file, e);
        }
        return null;
    }

    private static List<String> wordLines(Path file) throws IOException {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            ZipEntry entry = zip.getEntry("word/document.xml");
            if (entry == null) throw new IOException("DOCX inválido: word/document.xml ausente");
            return paragraphs(readLimited(zip, entry, MAX_XML_BYTES), "</w:p>", WORD_TEXT);
        }
    }

    private static List<String> slideLines(Path file) throws IOException {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            ZipEntry first = null;
            int firstNumber = Integer.MAX_VALUE;
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry e = entries.nextElement();
                Matcher m = SLIDE_NAME.matcher(e.getName());
                if (m.matches()) {
                    int n = Integer.parseInt(m.group(1));
                    if (n < firstNumber) {
                        firstNumber = n;
                        first = e;
                    }
                }
            }
            if (first == null) throw new IOException("PPTX inválido: nenhum slide encontrado");
            return paragraphs(readLimited(zip, first, MAX_XML_BYTES), "</a:p>", SLIDE_TEXT);
        }
    }

    private static List<String> paragraphs(byte[] xmlBytes, String paragraphEnd, Pattern textPattern) {
        String xml = new String(xmlBytes, StandardCharsets.UTF_8);
        List<String> lines = new ArrayList<>();
        for (String paragraph : xml.split(paragraphEnd)) {
            Matcher m = textPattern.matcher(paragraph);
            StringBuilder sb = new StringBuilder();
            while (m.find()) sb.append(unescapeXml(m.group(1)));
            String text = sb.toString().strip();
            if (!text.isEmpty()) lines.add(text);
            if (lines.size() >= MAX_LINES) break;
        }
        return lines;
    }

    private static byte[] readLimited(ZipFile zip, ZipEntry entry, int limit) throws IOException {
        try (InputStream in = zip.getInputStream(entry)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while (out.size() < limit && (n = in.read(buf, 0, Math.min(buf.length, limit - out.size()))) > 0) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }

    private static String unescapeXml(String s) {
        if (s.indexOf('&') < 0) return s;
        Matcher m = Pattern.compile("&(#x?[0-9a-fA-F]+|amp|lt|gt|quot|apos);").matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String ent = m.group(1);
            String rep;
            switch (ent) {
                case "amp" -> rep = "&";
                case "lt" -> rep = "<";
                case "gt" -> rep = ">";
                case "quot" -> rep = "\"";
                case "apos" -> rep = "'";
                default -> {
                    try {
                        int cp = ent.startsWith("#x") ? Integer.parseInt(ent.substring(2), 16)
                                : Integer.parseInt(ent.substring(1));
                        rep = new String(Character.toChars(cp));
                    } catch (IllegalArgumentException e) {
                        rep = m.group();
                    }
                }
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    // ---------- TXT ----------

    private static List<String> readTextLines(Path file) throws IOException {
        byte[] bytes;
        try (InputStream in = Files.newInputStream(file)) {
            bytes = in.readNBytes(MAX_TEXT_BYTES);
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            // Corte no meio de um caractere UTF-8 também cai aqui; para uma miniatura isso é aceitável.
            text = new String(bytes, StandardCharsets.ISO_8859_1);
        }
        if (text.startsWith("﻿")) text = text.substring(1);
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\\R", -1)) {
            lines.add(line);
            if (lines.size() >= MAX_LINES) break;
        }
        return lines;
    }

    // ---------- desenho da "página" ----------

    private static BufferedImage textPage(List<String> lines) {
        BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, WIDTH, HEIGHT);
            g.setColor(new Color(0xD5DCE5));
            g.drawRect(0, 0, WIDTH - 1, HEIGHT - 1);

            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            g.setColor(new Color(0x374151));
            FontMetrics fm = g.getFontMetrics();
            int margin = 14;
            int lineHeight = fm.getHeight() + 1;
            int maxWidth = WIDTH - 2 * margin;
            int y = margin + fm.getAscent();

            outer:
            for (String raw : lines) {
                String line = raw.replace("\t", "    ");
                if (line.isBlank()) {
                    y += lineHeight / 2;
                    if (y > HEIGHT - margin) break;
                    continue;
                }
                for (String part : wrap(line, fm, maxWidth)) {
                    if (y > HEIGHT - margin) break outer;
                    g.drawString(part, margin, y);
                    y += lineHeight;
                }
            }
        } finally {
            g.dispose();
        }
        return img;
    }

    private static List<String> wrap(String line, FontMetrics fm, int maxWidth) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : line.split(" ", -1)) {
            String candidate = cur.length() == 0 ? word : cur + " " + word;
            if (fm.stringWidth(candidate) <= maxWidth) {
                cur.setLength(0);
                cur.append(candidate);
                continue;
            }
            if (cur.length() > 0) {
                out.add(cur.toString());
                cur.setLength(0);
            }
            // Palavra maior que a linha: quebra por caractere.
            String rest = word;
            while (fm.stringWidth(rest) > maxWidth && rest.length() > 1) {
                int cut = rest.length() - 1;
                while (cut > 1 && fm.stringWidth(rest.substring(0, cut)) > maxWidth) cut--;
                out.add(rest.substring(0, cut));
                rest = rest.substring(cut);
            }
            cur.append(rest);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }
}
