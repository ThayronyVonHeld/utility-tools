package com.sgr.utilitytools_v1.documents;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.util.Locale;
import java.util.function.Consumer;

public class DocumentCard extends VBox {

    private final Documents document;
    private final StackPane previewContainer;

    public DocumentCard(
            Documents document,
            DocumentsService service,
            Consumer<Documents> onOpen,
            Consumer<Documents> onDelete
    ) {
        this.document = document;

        getStyleClass().add("document-card");
        setPrefWidth(220);
        setMinWidth(220);
        setMaxWidth(220);
        setCursor(Cursor.HAND);

        // 1. Área superior de pré-visualização
        previewContainer = new StackPane();
        previewContainer.getStyleClass().add("card-preview");
        previewContainer.setPrefHeight(132);
        previewContainer.setMinHeight(132);
        previewContainer.setMaxHeight(132);

        Rectangle clip = new Rectangle(220, 132);
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        previewContainer.setClip(clip);

        // Placeholder inicial enquanto a prévia carrega
        previewContainer.getChildren().add(buildFallbackVisual());

        // Badge de formato (PDF, DOCX, PPTX, TXT)
        Label badge = new Label(document.getExtensao().getLabel());
        badge.getStyleClass().addAll(
                "format-badge",
                "badge-" + document.getExtensao().name().toLowerCase(Locale.ROOT)
        );
        StackPane.setAlignment(badge, Pos.TOP_LEFT);
        StackPane.setMargin(badge, new Insets(8, 0, 0, 8));

        // Botão de remover documento
        Button deleteButton = new Button("✕");
        deleteButton.getStyleClass().add("card-delete-btn");
        deleteButton.setTooltip(new Tooltip("Remover documento"));
        deleteButton.setOnAction(event -> {
            event.consume();
            onDelete.accept(document);
        });
        StackPane.setAlignment(deleteButton, Pos.TOP_RIGHT);
        StackPane.setMargin(deleteButton, new Insets(8, 8, 0, 0));

        previewContainer.getChildren().addAll(badge, deleteButton);

        // 2. Área inferior de metadados
        VBox body = new VBox(6);
        body.getStyleClass().add("card-body");
        body.setPadding(new Insets(10, 12, 12, 12));

        Label nameLabel = new Label(document.getNomeOriginal());
        nameLabel.getStyleClass().add("card-title");
        nameLabel.setWrapText(true);
        nameLabel.setMaxHeight(40);
        nameLabel.setTooltip(new Tooltip(document.getNomeOriginal()));

        HBox metaRow = new HBox(6);
        metaRow.setAlignment(Pos.CENTER_LEFT);

        Label dateLabel = new Label(document.getFormattedDate());
        dateLabel.getStyleClass().add("card-meta");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label sizeLabel = new Label(document.getFormattedSize());
        sizeLabel.getStyleClass().add("card-meta");

        metaRow.getChildren().addAll(dateLabel, spacer, sizeLabel);
        body.getChildren().addAll(nameLabel, metaRow);

        getChildren().addAll(previewContainer, body);

        // Clique no card abre no programa padrão do sistema operacional
        setOnMouseClicked(event -> {
            if (!event.isConsumed()) {
                onOpen.accept(document);
            }
        });

        // Carregamento assíncrono da miniatura ou snippet
        service.loadPreviewAsync(document).thenAccept(preview -> Platform.runLater(() -> applyPreview(preview, badge, deleteButton)));
    }

    private void applyPreview(DocumentPreviewService.PreviewData preview, Label badge, Button deleteButton) {
        if (preview == null) {
            return;
        }
        if (preview.hasThumbnail()) {
            ImageView imageView = new ImageView(preview.thumbnail());
            imageView.setFitWidth(220);
            imageView.setFitHeight(132);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);
            previewContainer.getChildren().setAll(imageView, badge, deleteButton);
        } else if (preview.hasSnippet()) {
            VBox sheet = new VBox(4);
            sheet.getStyleClass().add("snippet-sheet");
            sheet.setPadding(new Insets(28, 12, 10, 12));

            Label snippetLabel = new Label(preview.textSnippet());
            snippetLabel.getStyleClass().add("snippet-text");
            snippetLabel.setWrapText(true);
            sheet.getChildren().add(snippetLabel);

            previewContainer.getChildren().setAll(sheet, badge, deleteButton);
        }
    }

    private VBox buildFallbackVisual() {
        VBox box = new VBox(4);
        box.setAlignment(Pos.CENTER);

        Label iconLabel = new Label(switch (document.getExtensao()) {
            case PDF -> "PDF";
            case DOCX -> "DOC";
            case PPTX -> "PPT";
            case TXT -> "TXT";
        });
        iconLabel.getStyleClass().add("fallback-ext-label");
        iconLabel.setStyle("-fx-text-fill: " + document.getExtensao().getBadgeColor() + ";");

        box.getChildren().add(iconLabel);
        return box;
    }
}
