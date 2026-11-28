package com.sgr.utilitytools_v1.documents;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class DocumentsController {

    private static final String ALL_FORMATS_OPTION = "Todos os formatos";

    @FXML
    private Label lblCount;

    @FXML
    private Button btnAddDocument;

    @FXML
    private TextField txtSearch;

    @FXML
    private ComboBox<String> cmbFormat;

    @FXML
    private ComboBox<DocumentFilter.DatePreset> cmbDatePreset;

    @FXML
    private DatePicker dpStartDate;

    @FXML
    private DatePicker dpEndDate;

    @FXML
    private ComboBox<DocumentFilter.SortOption> cmbSort;

    @FXML
    private Button btnClearFilters;

    @FXML
    private ScrollPane scrollPane;

    @FXML
    private FlowPane cardsGrid;

    @FXML
    private VBox emptyStateBox;

    @FXML
    private Label lblEmptyTitle;

    @FXML
    private Label lblEmptySubtitle;

    private final DocumentsService documentsService;

    public DocumentsController() {
        this(new DocumentsService());
    }

    public DocumentsController(DocumentsService documentsService) {
        this.documentsService = documentsService;
    }

    @FXML
    public void initialize() {
        setupFilterControls();
        refreshDocuments();
    }

    private void setupFilterControls() {
        cmbFormat.getItems().setAll(
                ALL_FORMATS_OPTION,
                DocumentType.PDF.getLabel(),
                DocumentType.DOCX.getLabel(),
                DocumentType.PPTX.getLabel(),
                DocumentType.TXT.getLabel()
        );
        cmbFormat.getSelectionModel().selectFirst();

        cmbDatePreset.getItems().setAll(DocumentFilter.DatePreset.values());
        cmbDatePreset.getSelectionModel().select(DocumentFilter.DatePreset.ALL);

        cmbSort.getItems().setAll(DocumentFilter.SortOption.values());
        cmbSort.getSelectionModel().select(DocumentFilter.SortOption.DATE_DESC);

        toggleCustomDatePickers(false);

        txtSearch.textProperty().addListener((obs, oldVal, newVal) -> refreshDocuments());
        cmbFormat.valueProperty().addListener((obs, oldVal, newVal) -> refreshDocuments());
        cmbSort.valueProperty().addListener((obs, oldVal, newVal) -> refreshDocuments());

        cmbDatePreset.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isCustom = newVal == DocumentFilter.DatePreset.CUSTOM;
            toggleCustomDatePickers(isCustom);
            refreshDocuments();
        });

        dpStartDate.valueProperty().addListener((obs, oldVal, newVal) -> refreshDocuments());
        dpEndDate.valueProperty().addListener((obs, oldVal, newVal) -> refreshDocuments());
    }

    private void toggleCustomDatePickers(boolean visible) {
        dpStartDate.setVisible(visible);
        dpStartDate.setManaged(visible);
        dpEndDate.setVisible(visible);
        dpEndDate.setManaged(visible);
    }

    @FXML
    private void handleAddDocument() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Selecionar documentos");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Documentos suportados (PDF, DOCX, PPTX, TXT)", DocumentType.allGlobPatterns()),
                new FileChooser.ExtensionFilter("PDF (*.pdf)", "*.pdf"),
                new FileChooser.ExtensionFilter("Word (*.docx)", "*.docx"),
                new FileChooser.ExtensionFilter("PowerPoint (*.pptx)", "*.pptx"),
                new FileChooser.ExtensionFilter("Texto (*.txt)", "*.txt")
        );

        Window owner = btnAddDocument.getScene() != null ? btnAddDocument.getScene().getWindow() : null;
        List<File> selectedFiles = fileChooser.showOpenMultipleDialog(owner);
        if (selectedFiles == null || selectedFiles.isEmpty()) {
            return;
        }

        List<String> errors = new ArrayList<>();
        for (File file : selectedFiles) {
            try {
                documentsService.importDocument(file.toPath());
            } catch (Exception ex) {
                errors.add(file.getName() + ": " + ex.getMessage());
            }
        }

        refreshDocuments();

        if (!errors.isEmpty()) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Alguns arquivos não puderam ser importados",
                    String.join("\n", errors)
            );
        }
    }

    @FXML
    private void handleClearFilters() {
        txtSearch.clear();
        cmbFormat.getSelectionModel().selectFirst();
        cmbDatePreset.getSelectionModel().select(DocumentFilter.DatePreset.ALL);
        dpStartDate.setValue(null);
        dpEndDate.setValue(null);
        cmbSort.getSelectionModel().select(DocumentFilter.SortOption.DATE_DESC);
        refreshDocuments();
    }

    public void refreshDocuments() {
        try {
            DocumentType selectedFormat = parseSelectedFormat();
            List<Documents> filtered = documentsService.queryDocuments(
                    txtSearch.getText(),
                    selectedFormat,
                    cmbDatePreset.getValue(),
                    dpStartDate.getValue(),
                    dpEndDate.getValue(),
                    cmbSort.getValue()
            );

            int total = documentsService.listAll().size();
            updateCounterLabel(filtered.size(), total);
            renderCards(filtered, total == 0);
        } catch (IOException ex) {
            showAlert(Alert.AlertType.ERROR, "Erro ao carregar documentos", ex.getMessage());
        }
    }

    private void renderCards(List<Documents> documents, boolean libraryIsEmpty) {
        cardsGrid.getChildren().clear();

        if (documents.isEmpty()) {
            scrollPane.setVisible(false);
            scrollPane.setManaged(false);
            emptyStateBox.setVisible(true);
            emptyStateBox.setManaged(true);

            if (libraryIsEmpty) {
                lblEmptyTitle.setText("Nenhum documento cadastrado");
                lblEmptySubtitle.setText("Clique em \"+ Adicionar Documento\" para importar arquivos PDF, DOCX, PPTX ou TXT.");
            } else {
                lblEmptyTitle.setText("Nenhum documento encontrado");
                lblEmptySubtitle.setText("Ajuste os filtros de pesquisa, formato ou data para visualizar os documentos.");
            }
            return;
        }

        emptyStateBox.setVisible(false);
        emptyStateBox.setManaged(false);
        scrollPane.setVisible(true);
        scrollPane.setManaged(true);

        for (Documents doc : documents) {
            DocumentCard card = new DocumentCard(
                    doc,
                    documentsService,
                    this::openDocument,
                    this::confirmAndDeleteDocument
            );
            cardsGrid.getChildren().add(card);
        }
    }

    private void openDocument(Documents doc) {
        CompletableFuture.runAsync(() -> {
            try {
                documentsService.openWithSystemDefault(doc);
            } catch (IOException ex) {
                Platform.runLater(() -> showAlert(
                        Alert.AlertType.ERROR,
                        "Não foi possível abrir o documento",
                        "Falha ao abrir \"" + doc.getNomeOriginal() + "\":\n" + ex.getMessage()
                ));
            }
        });
    }

    private void confirmAndDeleteDocument(Documents doc) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Remover documento");
        confirm.setHeaderText("Remover \"" + doc.getNomeOriginal() + "\"?");
        confirm.setContentText("O arquivo copiado pela aplicação e seus metadados serão excluídos permanentemente.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                documentsService.removeDocument(doc);
                refreshDocuments();
            } catch (IOException ex) {
                showAlert(Alert.AlertType.ERROR, "Erro ao remover documento", ex.getMessage());
            }
        }
    }

    private DocumentType parseSelectedFormat() {
        String selected = cmbFormat.getValue();
        if (selected == null || ALL_FORMATS_OPTION.equals(selected)) {
            return null;
        }
        return DocumentType.fromExtension(selected).orElse(null);
    }

    private void updateCounterLabel(int shown, int total) {
        if (total == 0) {
            lblCount.setText("0 documentos");
        } else if (shown == total) {
            lblCount.setText(total + (total == 1 ? " documento" : " documentos"));
        } else {
            lblCount.setText("Exibindo " + shown + " de " + total + " documentos");
        }
    }

    private void showAlert(Alert.AlertType type, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle("Documentos");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}