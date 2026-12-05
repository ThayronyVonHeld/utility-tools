package com.sgr.utilitytools_v1.dashboard;

import com.sgr.utilitytools_v1.util.Theme;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.AlarmsOverview;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.DashboardAlarmSummary;
import com.sgr.utilitytools_v1.dashboard.DashboardModels.UpcomingAgendaCardItem;
import com.sgr.utilitytools_v1.quicknotes.QuickNote;
import com.sgr.utilitytools_v1.quicknotes.QuickNotesDialogHelper;
import com.sgr.utilitytools_v1.navigation.Navigator;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;

public class DashboardController {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter HEADER_DATE_FMT =
            DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", PT_BR);

    private DashboardPageFactory pageFactory;

    @FXML private Label lblGreeting;
    @FXML private Label lblTodayDate;
    @FXML private StackPane paneDashboard;

    // 1. Atalhos Rápidos
    @FXML private FlowPane shortcutsContainer;

    // 2. Próximos eventos (Agenda)
    @FXML private VBox upcomingEventsList;

    // 3. Alarmes ativos
    @FXML private Label lblActiveAlarmsBadge;
    @FXML private VBox activeAlarmsList;

    // 4. Notas rápidas
    @FXML private VBox recentNotesList;

    private final DashboardService dashboardService;
    private Consumer<DashboardShortcut> navigationHandler;

    public DashboardController() {
        this(DashboardService.getInstance());
    }

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }
    /**
     * Permite injetar a resolução shortcut → página. Se não for configurada,
     * o fallback exibe um placeholder informativo.
     */
    public void setPageFactory(DashboardPageFactory pageFactory) {
        this.pageFactory = pageFactory;
    }
    /**
     * Registra o callback de navegação conectado ao Navigator / MainController.
     */
    public void setNavigationHandler(Consumer<DashboardShortcut> navigationHandler) {
        this.navigationHandler = navigationHandler;
    }

    @FXML
    public void initialize() {
        refreshDashboard();
    }

    @FXML
    public void refreshDashboard() {
        updateGreetingHeader();
        renderShortcuts();
        renderUpcomingEventsCard();
        renderActiveAlarmsCard();
        renderQuickNotesCard();
    }

    private void updateGreetingHeader() {
        int hour = LocalTime.now().getHour();
        String greeting = hour < 12 ? "Bom dia" : (hour < 18 ? "Boa tarde" : "Boa noite");
        lblGreeting.setText(greeting + " • Central de Produtividade");

        String formattedDate = LocalDate.now().format(HEADER_DATE_FMT);
        lblTodayDate.setText(formattedDate.substring(0, 1).toUpperCase(PT_BR) + formattedDate.substring(1));
    }

    // ==================== 1. ATALHOS RÁPIDOS ====================

    private void renderShortcuts() {
        shortcutsContainer.getChildren().clear();
        try {
            List<DashboardShortcut> shortcuts = dashboardService.getSelectedShortcuts();
            if (shortcuts.isEmpty()) {
                Label empty = new Label("Nenhum atalho selecionado. Clique em \"Personalizar\" para adicionar.");
                empty.getStyleClass().add("muted-text");
                shortcutsContainer.getChildren().add(empty);
                return;
            }

            for (DashboardShortcut shortcut : shortcuts) {
                shortcutsContainer.getChildren().add(buildShortcutCard(shortcut));
            }
        } catch (IOException ex) {
            showError("Erro ao carregar atalhos rápidos", ex.getMessage());
        }
    }

    private HBox buildShortcutCard(DashboardShortcut shortcut) {
        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(12, 14, 12, 14));
        card.setPrefWidth(215);
        card.setMinWidth(200);
        card.getStyleClass().add("shortcut-card");

        StackPane iconBox = new StackPane();
        iconBox.setMinSize(38, 38);
        iconBox.setPrefSize(38, 38);
        iconBox.getStyleClass().add("shortcut-icon-box");
        // Só passa a cor do atalho como dado; o visual fica no CSS (.shortcut-icon-box / .shortcut-icon-label).
        iconBox.setStyle("-accent-color: " + shortcut.getAccentColor() + "; -accent-soft: " + shortcut.getAccentColor() + "1A;");

        Label iconLbl = new Label(shortcut.getBadgeSymbol());
        iconLbl.getStyleClass().add("shortcut-icon-label");
        iconBox.getChildren().add(iconLbl);

        VBox labels = new VBox(2);
        Label title = new Label(shortcut.getTitle());
        title.getStyleClass().add("shortcut-title");
        Label sub = new Label(shortcut.getSubtitle());
        sub.getStyleClass().add("shortcut-subtitle");
        labels.getChildren().addAll(title, sub);
        HBox.setHgrow(labels, Priority.ALWAYS);

        Label arrow = new Label("›");
        arrow.getStyleClass().add("shortcut-arrow");

        card.getChildren().addAll(iconBox, labels, arrow);
        card.setOnMouseClicked(e -> triggerShortcutNavigation(shortcut));
        return card;
    }

    @FXML
    private void handleCustomizeShortcuts() {
        try {
            List<DashboardShortcut> current = new ArrayList<>(dashboardService.getSelectedShortcuts());

            Dialog<ButtonType> dialog = new Dialog<>();
            Theme.apply(dialog);
            dialog.setTitle("Personalizar Atalhos Rápidos");
            dialog.setHeaderText("Escolha e ordene os cards de acesso rápido do Dashboard");

            ButtonType saveBtn = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

            // Monta lista ordenada colocando os já selecionados no topo
            List<DashboardShortcut> orderedCatalog = new ArrayList<>(current);
            for (DashboardShortcut candidate : DashboardShortcut.values()) {
                if (!orderedCatalog.contains(candidate)) {
                    orderedCatalog.add(candidate);
                }
            }

            VBox rowsContainer = new VBox(8);
            rowsContainer.setPadding(new Insets(14));
            rowsContainer.setPrefWidth(420);

            Map<DashboardShortcut, CheckBox> checkMap = new LinkedHashMap<>();
            Runnable rebuildRows = new Runnable() {
                @Override
                public void run() {
                    rowsContainer.getChildren().clear();
                    for (int i = 0; i < orderedCatalog.size(); i++) {
                        final int index = i;
                        DashboardShortcut sc = orderedCatalog.get(i);

                        CheckBox cb = checkMap.computeIfAbsent(sc, k -> {
                            CheckBox box = new CheckBox(sc.getBadgeSymbol() + "  " + sc.getTitle());
                            box.setSelected(current.contains(sc));
                            box.getStyleClass().add("shortcut-option");
                            return box;
                        });

                        Region spacer = new Region();
                        HBox.setHgrow(spacer, Priority.ALWAYS);

                        Button btnUp = new Button("↑");
                        btnUp.setDisable(index == 0);
                        btnUp.setOnAction(e -> {
                            DashboardShortcut moved = orderedCatalog.remove(index);
                            orderedCatalog.add(index - 1, moved);
                            this.run();
                        });

                        Button btnDown = new Button("↓");
                        btnDown.setDisable(index == orderedCatalog.size() - 1);
                        btnDown.setOnAction(e -> {
                            DashboardShortcut moved = orderedCatalog.remove(index);
                            orderedCatalog.add(index + 1, moved);
                            this.run();
                        });

                        HBox row = new HBox(8, cb, spacer, btnUp, btnDown);
                        row.setAlignment(Pos.CENTER_LEFT);
                        row.setPadding(new Insets(6, 10, 6, 10));
                        row.getStyleClass().add("shortcut-option-row");
                        rowsContainer.getChildren().add(row);
                    }
                }
            };

            rebuildRows.run();
            dialog.getDialogPane().setContent(rowsContainer);

            Optional<ButtonType> res = dialog.showAndWait();
            if (res.isPresent() && res.get() == saveBtn) {
                List<DashboardShortcut> updated = orderedCatalog.stream()
                        .filter(sc -> checkMap.get(sc).isSelected())
                        .toList();
                dashboardService.updateSelectedShortcuts(updated);
                renderShortcuts();
            }
        } catch (IOException ex) {
            showError("Erro ao personalizar atalhos", ex.getMessage());
        }
    }

    private void triggerShortcutNavigation(DashboardShortcut shortcut) {
        if (shortcut == DashboardShortcut.QUICK_NOTES) {
            handleOpenAllNotes();
            return;
        }
        if (navigationHandler != null) {
            navigationHandler.accept(shortcut);   // MainController troca a view principal
            return;
        }
        openOverlayPage(shortcut);                // fallback: overlay no próprio dashboard
    }
    /**
     * Abre a página do shortcut como overlay dentro do paneDashboard.
     * Se já houver um overlay aberto, ele é fechado antes (comportamento
     * previsível: no máximo uma página sobreposta por vez).
     *
     * Público para que o MainController também possa usar, se desejar.
     */
    public void openOverlayPage(DashboardShortcut shortcut) {
        if (shortcut == null) return;

        Node content;
        try {
            if (pageFactory != null) {
                content = pageFactory.createPage(shortcut);
            } else if (shortcut.targetView().isPresent()) {
                content = Navigator.loadViewNode(shortcut.targetView().get());
            } else {
                content = buildPlaceholderPage(shortcut);
            }
        } catch (Exception ex) {
            showError("Erro ao abrir " + shortcut.getTitle(), ex.getMessage());
            return;
        }
        if (content == null) return;     // factory decidiu não abrir

        Navigator.openOverlay(shortcut.getTitle(), content);
    }

    /** Mantido como wrapper: qualquer chamada externa continua funcionando. */
    public void closeOverlayPage() {
        Navigator.closeOverlay();
    }

    /** Fallback quando nem navigationHandler nem pageFactory estão configurados. */
    private Node buildPlaceholderPage(DashboardShortcut shortcut) {
        VBox box = new VBox(10);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(24));
        box.getStyleClass().add("inner-item-box");

        Label msg = new Label("Página ainda não conectada: " + shortcut.getTitle());
        msg.getStyleClass().add("muted-text");

        Label hint = new Label(
                "Conecte DashboardController.setNavigationHandler(...) ou "
                        + "DashboardController.setPageFactory(...) no MainController."
        );
        hint.getStyleClass().add("muted-text");
        hint.setWrapText(true);

        box.getChildren().addAll(msg, hint);
        return box;
    }
    // ==================== 2. PRÓXIMOS EVENTOS (AGENDA) ====================

    private void renderUpcomingEventsCard() {
        upcomingEventsList.getChildren().clear();
        try {
            List<UpcomingAgendaCardItem> items = dashboardService.getUpcomingAgendaItems(2);
            if (items.isEmpty()) {
                Label empty = new Label("Nenhum compromisso ou tarefa pendente na agenda.");
                empty.getStyleClass().add("muted-text");
                empty.setWrapText(true);
                upcomingEventsList.getChildren().add(empty);
                return;
            }

            for (UpcomingAgendaCardItem item : items) {
                upcomingEventsList.getChildren().add(buildAgendaRow(item));
            }
        } catch (IOException ex) {
            Label err = new Label("Não foi possível carregar a agenda.");
            err.getStyleClass().add("muted-text");
            upcomingEventsList.getChildren().add(err);
        }
    }

    private HBox buildAgendaRow(UpcomingAgendaCardItem item) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10));
        row.getStyleClass().add("inner-item-box");

        // Badge de data (Ex.: 30 / NOV)
        VBox dateBadge = new VBox(0);
        dateBadge.setAlignment(Pos.CENTER);
        dateBadge.setMinSize(44, 46);
        dateBadge.setPrefSize(44, 46);
        dateBadge.getStyleClass().add(item.isEvent() ? "date-badge-event" : "date-badge-task");

        Label lblDay = new Label(item.dayNumber());
        lblDay.getStyleClass().add("date-badge-day");

        Label lblMonth = new Label(item.monthShort());
        lblMonth.getStyleClass().add("date-badge-month");

        dateBadge.getChildren().addAll(lblDay, lblMonth);

        // Título e horário relativo
        VBox details = new VBox(3);
        Label lblTitle = new Label(item.title());
        lblTitle.getStyleClass().add("item-primary-text");

        Label lblWhen = new Label(item.whenLabel());
        lblWhen.getStyleClass().add("item-secondary-text");

        details.getChildren().addAll(lblTitle, lblWhen);
        HBox.setHgrow(details, Priority.ALWAYS);

        // Tag (Tarefa / Evento)
        Label typeBadge = new Label(item.typeLabel());
        typeBadge.getStyleClass().add(item.isEvent() ? "tag-event" : "tag-task");

        row.getChildren().addAll(dateBadge, details, typeBadge);
        row.setOnMouseClicked(e -> triggerShortcutNavigation(DashboardShortcut.CALENDAR_AGENDA));
        return row;
    }

    @FXML
    private void handleOpenFullAgenda() {
        triggerShortcutNavigation(DashboardShortcut.CALENDAR_AGENDA);
    }

    // ==================== 3. ALARMES ATIVOS ====================

    private void renderActiveAlarmsCard() {
        activeAlarmsList.getChildren().clear();
        AlarmsOverview overview = dashboardService.getAlarmsOverview(2);

        lblActiveAlarmsBadge.setText(overview.getActiveCounterBadge());

        if (overview.nextAlarms().isEmpty()) {
            Label empty = new Label("Nenhum alarme programado.");
            empty.getStyleClass().add("muted-text");
            activeAlarmsList.getChildren().add(empty);
            return;
        }

        for (DashboardAlarmSummary alarm : overview.nextAlarms()) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(10, 12, 10, 12));
            row.getStyleClass().add("inner-item-box");

            VBox left = new VBox(2);
            Label lblTime = new Label(alarm.formattedTime());
            lblTime.getStyleClass().add("alarm-time-text");

            Label lblSchedule = new Label(alarm.recurrenceLabel());
            lblSchedule.getStyleClass().add("item-secondary-text");

            left.getChildren().addAll(lblTime, lblSchedule);
            HBox.setHgrow(left, Priority.ALWAYS);

            Label lblStatus = new Label(alarm.getStatusText());
            lblStatus.getStyleClass().add(alarm.enabled() ? "status-pill-active" : "status-pill-inactive");

            row.getChildren().addAll(left, lblStatus);
            row.setOnMouseClicked(e -> triggerShortcutNavigation(DashboardShortcut.ALARMS));
            activeAlarmsList.getChildren().add(row);
        }
    }

    @FXML
    private void handleManageAlarms() {
        triggerShortcutNavigation(DashboardShortcut.ALARMS);
    }

    // ==================== 4. NOTAS RÁPIDAS ====================

    private void renderQuickNotesCard() {
        recentNotesList.getChildren().clear();
        try {
            List<QuickNote> recent = dashboardService.getRecentQuickNotes(1);
            if (recent.isEmpty()) {
                Label empty = new Label("Nenhuma nota rápida registrada ainda.");
                empty.getStyleClass().add("muted-text");
                recentNotesList.getChildren().add(empty);
                return;
            }

            for (QuickNote note : recent) {
                VBox noteBox = new VBox(5);
                noteBox.setPadding(new Insets(12));
                noteBox.getStyleClass().add("inner-item-box");

                Label lblTitle = new Label((note.isPinned() ? "📌 " : "") + note.getTitle());
                lblTitle.getStyleClass().add("item-primary-text");

                Label lblUpdated = new Label(note.getRelativeUpdatedLabel());
                lblUpdated.getStyleClass().add("note-timestamp-text");

                Label lblSnippet = new Label(note.getSnippet(110));
                lblSnippet.getStyleClass().add("note-snippet-text");
                lblSnippet.setWrapText(true);

                noteBox.getChildren().addAll(lblTitle, lblUpdated, lblSnippet);
                noteBox.setOnMouseClicked(e -> QuickNotesDialogHelper
                        .showNoteEditor(dashboardService.getQuickNotesService(), note)
                        .ifPresent(saved -> renderQuickNotesCard()));

                recentNotesList.getChildren().add(noteBox);
            }
        } catch (IOException ex) {
            Label err = new Label("Erro ao carregar notas recentes.");
            err.getStyleClass().add("muted-text");
            recentNotesList.getChildren().add(err);
        }
    }

    @FXML
    private void handleNewQuickNote() {
        QuickNotesDialogHelper
                .showNoteEditor(dashboardService.getQuickNotesService(), null)
                .ifPresent(saved -> renderQuickNotesCard());
    }

    @FXML
    private void handleOpenAllNotes() {
        QuickNotesDialogHelper.showAllNotesManager(
                dashboardService.getQuickNotesService(),
                this::renderQuickNotesCard
        );
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        Theme.apply(alert);
        alert.setTitle("Dashboard");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}