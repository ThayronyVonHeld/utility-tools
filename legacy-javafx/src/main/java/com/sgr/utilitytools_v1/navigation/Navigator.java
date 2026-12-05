package com.sgr.utilitytools_v1.navigation;

import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.function.Consumer;

public final class Navigator {

    private static final System.Logger LOG = System.getLogger(Navigator.class.getName());

    private static StackPane mainPane;
    private static Node currentOverlay;
    private static Object currentController;
    private static Consumer<View> onViewChanged;

    private Navigator() {}

    public static void setMainPane(StackPane pane) {
        mainPane = pane;
    }

    /** Controller da última view carregada via {@link #loadView}. */
    public static Object getCurrentController() {
        return currentController;
    }

    // ==================== NAVEGAÇÃO ====================

    /** Chamado (na thread da interface) sempre que uma tela é aberta com sucesso; usado pela sidebar. */
    public static void setOnViewChanged(Consumer<View> listener) {
        onViewChanged = listener;
    }

    public static void loadView(View view) {
        if (loadView(view.path()) && onViewChanged != null) {
            onViewChanged.accept(view);
        }
    }

    /** @return true se a tela foi carregada */
    public static boolean loadView(String fxml) {
        try {
            URL url = Navigator.class.getResource(fxml);
            if (url == null) {
                throw new IOException("FXML não encontrado: " + fxml);
            }
            FXMLLoader loader = new FXMLLoader(url);
            Parent root = loader.load();
            currentOverlay = null;                 // << carrega view: descarta overlay
            currentController = loader.getController();
            mainPane.getChildren().setAll(root);
            return true;
        } catch (Exception e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao carregar a tela " + fxml, e);
            Dialogs.error("Erro ao abrir a tela", "Não foi possível carregar a tela solicitada.");
            return false;
        }
    }

    /**
     * Carrega e devolve o nó do FXML, sem exibir.
     * Útil para quem quer abrir como overlay (Dashboard, diálogos, etc.).
     */
    public static Node loadViewNode(View view) throws IOException {
        URL url = Navigator.class.getResource(view.path());
        if (url == null) {
            throw new IOException("FXML não encontrado: " + view.path());
        }
        return FXMLLoader.load(url);
    }

    // ==================== OVERLAY ====================

    /**
     * Abre {@code content} sobreposto ao conteúdo atual em {@code mainPane}.
     * Uma barra com "← Voltar" é montada no topo; Esc também fecha.
     * Fecha qualquer overlay anterior (um por vez).
     */
    public static void openOverlay(String title, Node content) {
        if (mainPane == null || content == null) return;
        closeOverlay();

        // 1. Backdrop escurecido cobrindo toda a mainPane
        StackPane backdrop = new StackPane();
        backdrop.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        backdrop.getStyleClass().add("overlay-backdrop");

        // 2. Cabeçalho
        Button btnBack = new Button("← Voltar");
        btnBack.getStyleClass().add("ghost-button");
        btnBack.setOnAction(e -> closeOverlay());

        Label lblTitle = new Label(title != null ? title : "");
        lblTitle.getStyleClass().add("overlay-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, btnBack, lblTitle, spacer);
        header.setAlignment(Pos.CENTER_LEFT);

        // 3. Conteúdo com scroll (páginas longas como calendário/kanban)
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("transparent-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // 4. Card branco centralizado
        VBox card = new VBox(14, header, scroll);
        card.setPadding(new Insets(20, 24, 20, 24));
        card.setMaxWidth(1100);                              // não estoura em telas largas
        card.setMaxHeight(Double.MAX_VALUE);
        card.getStyleClass().add("overlay-card");

        StackPane.setAlignment(card, Pos.CENTER);
        StackPane.setMargin(card, new Insets(32));           // respiro em volta do card
        backdrop.getChildren().add(card);

        // 5. Esc fecha
        backdrop.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                closeOverlay();
                e.consume();
            }
        });
        backdrop.setFocusTraversable(true);

        // 6. Fade-in
        backdrop.setOpacity(0);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(150), backdrop);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        mainPane.getChildren().add(backdrop);
        currentOverlay = backdrop;
        Platform.runLater(backdrop::requestFocus);
    }

    public static void closeOverlay() {
        if (currentOverlay == null || mainPane == null) return;
        Node target = currentOverlay;
        currentOverlay = null;

        FadeTransition fadeOut = new FadeTransition(Duration.millis(150), target);
        fadeOut.setFromValue(target.getOpacity());
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(e -> mainPane.getChildren().remove(target));
        fadeOut.play();
    }

    public static boolean isOverlayOpen() {
        return currentOverlay != null;
    }
}