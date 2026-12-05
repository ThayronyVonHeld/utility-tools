package com.sgr.utilitytools_v1.app;

import org.junit.jupiter.api.Test;

import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guarda contra erros de interface que só apareceriam ao abrir a tela:
 * FXML malformado, controller sem o campo/ação que o FXML usa (NullPointerException ao clicar),
 * folha de estilo inexistente ou CSS com sintaxe que o JavaFX descarta em silêncio.
 * Lê os arquivos-fonte; não precisa de interface gráfica.
 */
class ResourcesConsistencyTest {

    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path JAVA = Path.of("src/main/java");

    private static List<Path> files(Path root, String suffix) throws IOException {
        try (Stream<Path> s = Files.walk(root)) {
            return s.filter(p -> p.toString().endsWith(suffix)).sorted().toList();
        }
    }

    private static String read(Path p) throws IOException {
        return Files.readString(p, StandardCharsets.UTF_8);
    }

    private static Document parse(Path fxml) throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(fxml.toFile());
    }

    @Test
    void everyFxmlIsWellFormedAndMatchesItsController() throws Exception {
        List<String> problems = new ArrayList<>();
        List<Path> fxmls = files(RESOURCES, ".fxml");
        assertTrue(!fxmls.isEmpty(), "nenhum FXML encontrado em " + RESOURCES.toAbsolutePath());

        for (Path fxml : fxmls) {
            String name = RESOURCES.relativize(fxml).toString();
            Document doc;
            try {
                doc = parse(fxml);
            } catch (Exception e) {
                problems.add(name + ": XML inválido (" + e.getMessage() + ")");
                continue;
            }

            Set<String> ids = new HashSet<>();
            NodeList all = doc.getElementsByTagName("*");
            for (int i = 0; i < all.getLength(); i++) {
                Element el = (Element) all.item(i);
                if (el.hasAttribute("fx:id")) ids.add(el.getAttribute("fx:id"));
            }

            String raw = read(fxml);

            // folhas de estilo referenciadas com "@arquivo.css" precisam existir
            Matcher css = Pattern.compile("stylesheets=\"@([^\"]+)\"").matcher(raw);
            while (css.find()) {
                if (!Files.exists(fxml.resolveSibling(css.group(1)))) {
                    problems.add(name + ": stylesheet inexistente " + css.group(1));
                }
            }

            Matcher ctrl = Pattern.compile("fx:controller=\"([^\"]+)\"").matcher(raw);
            if (!ctrl.find()) continue;
            Path source = JAVA.resolve(ctrl.group(1).replace('.', '/') + ".java");
            if (!Files.exists(source)) {
                problems.add(name + ": controller não encontrado (" + ctrl.group(1) + ")");
                continue;
            }
            String code = read(source);

            Matcher fields = Pattern.compile("@FXML\\s+(?:private\\s+|protected\\s+|public\\s+)?[\\w<>?, .]+?\\s+(\\w+)\\s*;").matcher(code);
            while (fields.find()) {
                if (!ids.contains(fields.group(1))) {
                    problems.add(name + ": campo @FXML '" + fields.group(1) + "' sem fx:id correspondente (ficaria null)");
                }
            }

            Matcher actions = Pattern.compile("\\bon[A-Z]\\w*=\"#(\\w+)\"").matcher(raw);
            while (actions.find()) {
                if (!Pattern.compile("void\\s+" + actions.group(1) + "\\s*\\(").matcher(code).find()) {
                    problems.add(name + ": ação #" + actions.group(1) + " sem método no controller");
                }
            }
        }
        assertTrue(problems.isEmpty(), "Problemas nos FXML:\n - " + String.join("\n - ", problems));
    }

    @Test
    void cssFilesHaveSyntaxJavaFxDoesNotDiscardSilently() throws Exception {
        List<String> problems = new ArrayList<>();
        for (Path css : files(RESOURCES, ".css")) {
            String name = RESOURCES.relativize(css).toString();
            String text = read(css);
            // remove comentários /* ... */ antes de analisar
            String code = text.replaceAll("(?s)/\\*.*?\\*/", "");

            long open = code.chars().filter(c -> c == '{').count();
            long close = code.chars().filter(c -> c == '}').count();
            if (open != close) problems.add(name + ": chaves desbalanceadas ({" + open + " e }" + close + ")");

            if (code.contains("//")) problems.add(name + ": '//' não é comentário em CSS do JavaFX (use /* */)");
            if (Pattern.compile(":!\\w").matcher(code).find()) problems.add(name + ": negação de pseudo-classe (:!x) não existe em CSS do JavaFX");
            if (Pattern.compile("-fx-[\\w-]+\\s*:\\s*[^;{}]*\\b(hover|focused|pressed):").matcher(code).find()) {
                problems.add(name + ": estado dentro do valor (ex.: 'cor hover: cor') é inválido e a declaração é descartada");
            }
        }
        assertTrue(problems.isEmpty(), "Problemas nos CSS:\n - " + String.join("\n - ", problems));
    }

    @Test
    void themeDefinesEveryTokenItUses() throws Exception {
        Path theme = RESOURCES.resolve("com/sgr/utilitytools_v1/app/theme.css");
        String code = read(theme).replaceAll("(?s)/\\*.*?\\*/", "");

        Set<String> defined = new HashSet<>();
        Matcher def = Pattern.compile("(-color-[a-z-]+)\\s*:").matcher(code);
        while (def.find()) defined.add(def.group(1));

        Set<String> used = new HashSet<>();
        Matcher use = Pattern.compile(":\\s*[^;{}]*?(-color-[a-z-]+)\\s*[;\\s]").matcher(code);
        while (use.find()) used.add(use.group(1));

        used.removeAll(defined);
        assertTrue(used.isEmpty(), "theme.css usa variáveis não definidas: " + used);
    }
}
