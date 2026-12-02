package com.sgr.utilitytools_v1.quicknotes;

import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.Optional;

/**
 * Diálogos reutilizáveis para criação rápida e gerenciamento completo de Notas Rápidas
 * a partir do Dashboard ou de atalhos.
 */
public final class QuickNotesDialogHelper {

    private static final System.Logger LOG = System.getLogger(QuickNotesDialogHelper.class.getName());

    private QuickNotesDialogHelper() {
    }

    public static Optional<QuickNote> showNoteEditor(QuickNotesService service, QuickNote existing) {
        boolean isEdit = existing != null;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Editar Nota Rápida" : "Nova Nota Rápida");
        dialog.setHeaderText(isEdit ? "Atualizar anotação operacional" : "Registrar anotação rápida");

        ButtonType saveBtn = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField txtTitle = new TextField(isEdit ? existing.getTitle() : "");
        txtTitle.setPromptText("Ex.: Configuração do servidor");
        txtTitle.setPrefWidth(360);

        TextArea txtBody = new TextArea(isEdit ? existing.getContent() : "");
        txtBody.setPromptText("Digite anotações, comandos, IPs ou lembretes rápidos...");
        txtBody.setPrefRowCount(6);
        txtBody.setWrapText(true);

        CheckBox chkPinned = new CheckBox("Fixar no topo das notas recentes");
        chkPinned.setSelected(isEdit && existing.isPinned());

        grid.addRow(0, new Label("Título:"), txtTitle);
        grid.addRow(1, new Label("Conteúdo:"), txtBody);
        grid.add(chkPinned, 1, 2);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == saveBtn) {
            try {
                QuickNote saved = service.createOrUpdate(
                        isEdit ? existing.getId() : null,
                        txtTitle.getText(),
                        txtBody.getText(),
                        chkPinned.isSelected()
                );
                return Optional.of(saved);
            } catch (Exception ex) {
                Alert err = new Alert(Alert.AlertType.ERROR);
                err.setTitle("Notas Rápidas");
                err.setHeaderText("Não foi possível salvar a nota");
                err.setContentText(ex.getMessage());
                err.showAndWait();
            }
        }
        return Optional.empty();
    }

    public static void showAllNotesManager(QuickNotesService service, Runnable onChanged) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Notas Rápidas");
        dialog.setHeaderText("Bloco de anotações rápidas do Projeto Canivete");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefSize(760, 470);

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));

        // Barra superior
        TextField txtSearch = new TextField();
        txtSearch.setPromptText("Pesquisar notas por título ou conteúdo...");
        HBox.setHgrow(txtSearch, Priority.ALWAYS);

        Button btnNew = new Button("+ Nova Nota");
        btnNew.setStyle("-fx-background-color: #2563EB; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");

        HBox topBar = new HBox(10, txtSearch, btnNew);
        topBar.setPadding(new Insets(0, 0, 12, 0));
        root.setTop(topBar);

        // Lista à esquerda
        ListView<QuickNote> listView = new ListView<>();
        listView.setPrefWidth(270);
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(QuickNote item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                VBox box = new VBox(3);
                box.setPadding(new Insets(4, 2, 4, 2));
                Label t = new Label((item.isPinned() ? "📌 " : "") + item.getTitle());
                t.setStyle("-fx-font-weight: bold; -fx-text-fill: #111827;");
                Label sub = new Label(item.getRelativeUpdatedLabel());
                sub.setStyle("-fx-font-size: 11px; -fx-text-fill: #6B7280;");
                box.getChildren().addAll(t, sub);
                setGraphic(box);
            }
        });

        // Editor à direita
        VBox editorPane = new VBox(10);
        editorPane.setPadding(new Insets(0, 0, 0, 14));

        TextField editTitle = new TextField();
        editTitle.setPromptText("Título da nota");
        TextArea editContent = new TextArea();
        editContent.setPromptText("Conteúdo da nota...");
        editContent.setWrapText(true);
        VBox.setVgrow(editContent, Priority.ALWAYS);

        CheckBox chkPin = new CheckBox("Fixar nota");
        Button btnSave = new Button("Salvar alterações");
        btnSave.setStyle("-fx-background-color: #2563EB; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;");
        Button btnDelete = new Button("Excluir");
        btnDelete.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #B91C1C; -fx-cursor: hand;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(8, chkPin, spacer, btnDelete, btnSave);
        actions.setAlignment(Pos.CENTER_LEFT);

        editorPane.getChildren().addAll(new Label("Título"), editTitle, new Label("Conteúdo"), editContent, actions);

        Runnable reloadList = () -> {
            try {
                listView.getItems().setAll(service.search(txtSearch.getText()));
                if (!listView.getItems().isEmpty() && listView.getSelectionModel().isEmpty()) {
                    listView.getSelectionModel().selectFirst();
                }
            } catch (IOException ex) {
                LOG.log(System.Logger.Level.ERROR, "Falha ao carregar as notas", ex);
                Dialogs.error("Notas Rápidas", "Não foi possível carregar as notas.");
            }
        };

        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldNote, selected) -> {
            if (selected == null) {
                editTitle.clear();
                editContent.clear();
                chkPin.setSelected(false);
                btnDelete.setDisable(true);
            } else {
                editTitle.setText(selected.getTitle());
                editContent.setText(selected.getContent());
                chkPin.setSelected(selected.isPinned());
                btnDelete.setDisable(false);
            }
        });

        txtSearch.textProperty().addListener((obs, o, n) -> reloadList.run());

        btnNew.setOnAction(e -> {
            listView.getSelectionModel().clearSelection();
            editTitle.clear();
            editContent.clear();
            chkPin.setSelected(false);
            editTitle.requestFocus();
        });

        btnSave.setOnAction(e -> {
            try {
                QuickNote selected = listView.getSelectionModel().getSelectedItem();
                QuickNote saved = service.createOrUpdate(
                        selected != null ? selected.getId() : null,
                        editTitle.getText(),
                        editContent.getText(),
                        chkPin.isSelected()
                );
                reloadList.run();
                listView.getSelectionModel().select(saved);
                if (onChanged != null) onChanged.run();
            } catch (Exception ex) {
                Alert err = new Alert(Alert.AlertType.WARNING, ex.getMessage());
                err.showAndWait();
            }
        });

        btnDelete.setOnAction(e -> {
            QuickNote selected = listView.getSelectionModel().getSelectedItem();
            if (selected == null) return;

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Excluir a nota \"" + selected.getTitle() + "\"? Esta ação não pode ser desfeita.",
                    ButtonType.OK, ButtonType.CANCEL);
            confirm.setTitle("Excluir nota");
            confirm.setHeaderText("Confirmar exclusão");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

            try {
                service.deleteNote(selected.getId());
                reloadList.run();
                if (onChanged != null) onChanged.run();
            } catch (IOException ex) {
                LOG.log(System.Logger.Level.ERROR, "Falha ao excluir a nota", ex);
                Dialogs.error("Notas Rápidas", "Não foi possível excluir a nota.");
            }
        });

        reloadList.run();
        root.setLeft(listView);
        root.setCenter(editorPane);

        dialog.getDialogPane().setContent(root);
        dialog.showAndWait();
    }
}