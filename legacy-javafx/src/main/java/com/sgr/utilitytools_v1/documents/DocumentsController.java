package com.sgr.utilitytools_v1.documents;

import com.sgr.utilitytools_v1.util.Theme;
import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Tela "Documentos": biblioteca em grelha de cards com pesquisa, filtros e ordenação. */
public class DocumentsController implements Initializable {

    private static final System.Logger LOG = System.getLogger(DocumentsController.class.getName());

    private static final String ALL_FORMATS = "Todos";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final double CARD_WIDTH = 190;
    private static final double PREVIEW_WIDTH = 170;
    private static final double PREVIEW_HEIGHT = 210;

    /** Uma thread só: copiar arquivos e gerar miniaturas não bloqueia a tela nem disputa disco entre si. */
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "documents-worker");
        t.setDaemon(true);
        return t;
    });

    // Lembra a pasta do último "Adicionar" enquanto o app estiver aberto.
    private static File lastDirectory;

    @FXML private TextField searchField;
    @FXML private ChoiceBox<String> formatChoice;
    @FXML private DatePicker fromDate;
    @FXML private DatePicker toDate;
    @FXML private ChoiceBox<DocumentSort> sortChoice;
    @FXML private Button directionButton;
    @FXML private Label countLabel;
    @FXML private Label emptyLabel;
    @FXML private ScrollPane scroll;
    @FXML private FlowPane grid;

    private final DocumentsService service = DocumentsService.getInstance();
    private final DocumentPreviewService previews = new DocumentPreviewService(service.getStorage());

    private List<Documents> all = new ArrayList<>();
    private boolean ascending = false; // padrão: mais recentes primeiro

    // Miniaturas já carregadas nesta sessão da tela, e documentos que sabemos não ter miniatura.
    private final Map<String, Image> thumbnailCache = new HashMap<>();
    private final Set<String> withoutThumbnail = new HashSet<>();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        formatChoice.getItems().add(ALL_FORMATS);
        for (DocumentFormat f : DocumentFormat.values()) {
            formatChoice.getItems().add(f.label());
        }
        formatChoice.getSelectionModel().selectFirst();

        sortChoice.setConverter(new StringConverter<>() {
            @Override public String toString(DocumentSort s) { return s == null ? "" : s.label(); }
            @Override public DocumentSort fromString(String s) { return null; }
        });
        sortChoice.getItems().addAll(DocumentSort.values());
        sortChoice.getSelectionModel().select(DocumentSort.DATE);

        searchField.textProperty().addListener((obs, o, n) -> refresh());
        formatChoice.valueProperty().addListener((obs, o, n) -> refresh());
        fromDate.valueProperty().addListener((obs, o, n) -> refresh());
        toDate.valueProperty().addListener((obs, o, n) -> refresh());
        sortChoice.valueProperty().addListener((obs, o, n) -> refresh());

        reload();
    }

    // ---------- ações ----------

    @FXML
    public void addDocuments() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Adicionar documentos");
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Documentos (PDF, DOCX, PPTX, TXT)",
                        "*.pdf", "*.docx", "*.pptx", "*.txt", "*.PDF", "*.DOCX", "*.PPTX", "*.TXT"),
                new FileChooser.ExtensionFilter("PDF", "*.pdf", "*.PDF"),
                new FileChooser.ExtensionFilter("Word (DOCX)", "*.docx", "*.DOCX"),
                new FileChooser.ExtensionFilter("PowerPoint (PPTX)", "*.pptx", "*.PPTX"),
                new FileChooser.ExtensionFilter("Texto (TXT)", "*.txt", "*.TXT"));

        Window window = grid.getScene() != null ? grid.getScene().getWindow() : null;
        List<File> chosen = chooser.showOpenMultipleDialog(window);
        if (chosen == null || chosen.isEmpty()) return;

        lastDirectory = chosen.get(0).getParentFile();
        List<Path> paths = chosen.stream().map(File::toPath).toList();

        WORKER.submit(() -> {
            List<String> failures = new ArrayList<>();
            int added = 0;
            for (Path p : paths) {
                try {
                    service.add(p);
                    added++;
                } catch (IllegalArgumentException | IOException e) {
                    LOG.log(System.Logger.Level.WARNING, "Falha ao adicionar " + p, e);
                    failures.add(p.getFileName() + ": " + e.getMessage());
                }
            }
            final int addedCount = added;
            Platform.runLater(() -> {
                if (addedCount > 0) reload();
                if (!failures.isEmpty()) {
                    Dialogs.error("Alguns arquivos não foram adicionados", String.join("\n", failures));
                }
            });
        });
    }

    @FXML
    public void clearFilters() {
        searchField.clear();
        formatChoice.getSelectionModel().selectFirst();
        fromDate.setValue(null);
        toDate.setValue(null);
        sortChoice.getSelectionModel().select(DocumentSort.DATE);
        ascending = false;
        updateDirectionButton();
        refresh();
    }

    @FXML
    public void toggleDirection() {
        ascending = !ascending;
        updateDirectionButton();
        refresh();
    }

    private void updateDirectionButton() {
        directionButton.setText(ascending ? "↑" : "↓");
    }

    private void open(Documents doc) {
        Path file = service.fileOf(doc);
        if (!Files.isRegularFile(file)) {
            Dialogs.error("Arquivo não encontrado",
                    "A cópia de \"" + doc.getOriginalName() + "\" não existe mais na pasta da aplicação. "
                            + "Remova este documento e cadastre-o novamente.");
            return;
        }
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Dialogs.error("Não foi possível abrir", "Este sistema não permite abrir arquivos pelo programa padrão.");
            return;
        }
        // Desktop.open pode demorar (ex.: Linux/GTK); fora da thread da interface.
        WORKER.submit(() -> {
            try {
                Desktop.getDesktop().open(file.toFile());
            } catch (IOException | RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Falha ao abrir " + file, e);
                Dialogs.error("Não foi possível abrir",
                        "Nenhum programa padrão conseguiu abrir \"" + doc.getOriginalName() + "\".");
            }
        });
    }

    private void confirmRemove(Documents doc) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Remover \"" + doc.getOriginalName() + "\" da biblioteca?\nA cópia guardada pela aplicação será apagada "
                        + "(o arquivo original não é afetado).",
                ButtonType.OK, ButtonType.CANCEL);
        Theme.apply(alert);
        alert.setTitle("Remover documento");
        alert.setHeaderText("Remover documento");
        alert.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            try {
                service.remove(doc);
                thumbnailCache.remove(doc.getId());
                withoutThumbnail.remove(doc.getId());
                reload();
            } catch (IOException e) {
                LOG.log(System.Logger.Level.ERROR, "Falha ao remover " + doc.getOriginalName(), e);
                Dialogs.error("Não foi possível remover", e.getMessage());
            }
        });
    }

    // ---------- lista / grelha ----------

    private void reload() {
        try {
            all = new ArrayList<>(service.list());
        } catch (IOException e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao ler documentos", e);
            Dialogs.error("Erro ao carregar documentos", "Não foi possível ler a biblioteca de documentos.");
            all = new ArrayList<>();
        }
        refresh();
    }

    private void refresh() {
        String selected = formatChoice.getValue();
        DocumentFormat format = selected == null || ALL_FORMATS.equals(selected)
                ? null : DocumentFormat.fromLabel(selected).orElse(null);

        DocumentQuery query = new DocumentQuery(searchField.getText(), format,
                fromDate.getValue(), toDate.getValue(), sortChoice.getValue(), ascending);
        List<Documents> shown = DocumentFilter.apply(all, query, ZoneId.systemDefault());

        grid.getChildren().clear();
        for (Documents d : shown) {
            grid.getChildren().add(buildCard(d));
        }

        countLabel.setText(shown.size() == all.size()
                ? all.size() + (all.size() == 1 ? " documento" : " documentos")
                : shown.size() + " de " + all.size() + " documentos");

        boolean empty = shown.isEmpty();
        emptyLabel.setVisible(empty);
        emptyLabel.setManaged(empty);
        scroll.setVisible(!empty);
        if (empty) {
            emptyLabel.setText(all.isEmpty()
                    ? "Nenhum documento cadastrado.\nClique em \"+ Adicionar\" para começar."
                    : "Nenhum documento encontrado com esses filtros.");
        }
    }

    private VBox buildCard(Documents doc) {
        StackPane preview = new StackPane();
        preview.getStyleClass().add("doc-preview");
        preview.setMinSize(PREVIEW_WIDTH, PREVIEW_HEIGHT);
        preview.setPrefSize(PREVIEW_WIDTH, PREVIEW_HEIGHT);
        preview.setMaxSize(PREVIEW_WIDTH, PREVIEW_HEIGHT);
        loadPreview(doc, preview);

        Label name = new Label(doc.getDisplayName());
        name.getStyleClass().add("doc-name");
        name.setMaxWidth(CARD_WIDTH - 20);
        name.setWrapText(true);
        name.setMinHeight(Region.USE_PREF_SIZE);

        String formatLabel = doc.getFormat() != null ? doc.getFormat().label() : doc.getExtension().toUpperCase();
        Label badge = new Label(formatLabel);
        badge.getStyleClass().addAll("doc-badge", "badge-" + doc.getExtension());

        Label size = new Label(FileSize.format(doc.getSizeBytes()));
        size.getStyleClass().add("doc-meta");
        HBox typeAndSize = new HBox(8, badge, size);
        typeAndSize.setAlignment(Pos.CENTER_LEFT);

        Label date = new Label(DATE_FORMAT.format(doc.getInsertedAt().atZone(ZoneId.systemDefault())));
        date.getStyleClass().add("doc-meta");

        Button remove = new Button("Remover");
        remove.getStyleClass().add("remove-button");
        remove.setOnAction(e -> confirmRemove(doc));
        // O clique no botão não pode "vazar" para o card e abrir o arquivo.
        remove.setOnMouseClicked(MouseEvent::consume);

        HBox footer = new HBox(date, new Region(), remove);
        HBox.setHgrow(footer.getChildren().get(1), Priority.ALWAYS);
        footer.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(6, preview, name, typeAndSize, footer);
        card.getStyleClass().add("doc-card");
        card.setPrefWidth(CARD_WIDTH);
        card.setMinWidth(CARD_WIDTH);
        card.setMaxWidth(CARD_WIDTH);
        card.setPadding(new Insets(10));
        card.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) open(doc);
        });
        return card;
    }

    // ---------- miniaturas ----------

    private void loadPreview(Documents doc, StackPane holder) {
        Image cached = thumbnailCache.get(doc.getId());
        if (cached != null) {
            showImage(holder, cached);
            return;
        }
        showPlaceholder(holder, doc);
        if (withoutThumbnail.contains(doc.getId())) return;

        WORKER.submit(() -> {
            Image image = previews.thumbnailFor(doc)
                    .map(p -> new Image(p.toUri().toString(), PREVIEW_WIDTH * 2, PREVIEW_HEIGHT * 2, true, true, false))
                    .filter(img -> !img.isError())
                    .orElse(null);
            Platform.runLater(() -> {
                if (image == null) {
                    withoutThumbnail.add(doc.getId());
                } else {
                    thumbnailCache.put(doc.getId(), image);
                    showImage(holder, image); // se o card já foi descartado por um filtro, é inofensivo
                }
            });
        });
    }

    private static void showImage(StackPane holder, Image image) {
        ImageView view = new ImageView(image);
        view.setFitWidth(PREVIEW_WIDTH);
        view.setFitHeight(PREVIEW_HEIGHT);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        holder.getChildren().setAll(view);
    }

    /** Ícone representativo (cor + extensão) enquanto a miniatura não existe, ou quando não é possível gerá-la. */
    private static void showPlaceholder(StackPane holder, Documents doc) {
        Label ext = new Label(doc.getExtension().toUpperCase());
        ext.getStyleClass().add("placeholder-ext");
        StackPane box = new StackPane(ext);
        box.getStyleClass().add("placeholder-" + doc.getExtension());
        box.setMaxSize(PREVIEW_WIDTH * 0.6, PREVIEW_HEIGHT * 0.5);
        holder.getChildren().setAll(box);
    }
}
