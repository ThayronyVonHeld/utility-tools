package com.sgr.utilitytools_v1.calendar;

import com.sgr.utilitytools_v1.util.Theme;
import com.sgr.utilitytools_v1.notification.AppNotification;
import com.sgr.utilitytools_v1.notification.NotificationCenterService;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

public class CalendarController {

    public enum ViewMode {
        MONTH,
        WEEK,
        DAY,
        AGENDA,
        KANBAN
    }

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter FULL_DATE_FMT = DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", PT_BR);
    private static final DateTimeFormatter SHORT_DAY_FMT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private Label lblCurrentPeriod;
    @FXML private Label lblSubtitle;

    @FXML private ToggleButton btnViewMonth;
    @FXML private ToggleButton btnViewWeek;
    @FXML private ToggleButton btnViewDay;
    @FXML private ToggleButton btnViewAgenda;
    @FXML private ToggleButton btnViewKanban;

    @FXML private StackPane workspaceContainer;
    @FXML private VBox toastContainer;

    private final CalendarService calendarService;
    private LocalDate selectedDate = LocalDate.now();
    private ViewMode currentMode = ViewMode.MONTH;
    private Consumer<AppNotification> notificationListener;

    public CalendarController() {
        this(CalendarService.getInstance());
    }

    public CalendarController(CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    @FXML
    public void initialize() {
        setupViewToggleGroup();
        setupNotificationToastHook();
        // O agendador de lembretes é iniciado uma única vez na abertura do app (MainController).
        renderCurrentView();
    }

    private void setupViewToggleGroup() {
        ToggleGroup group = new ToggleGroup();
        btnViewMonth.setToggleGroup(group);
        btnViewWeek.setToggleGroup(group);
        btnViewDay.setToggleGroup(group);
        btnViewAgenda.setToggleGroup(group);
        btnViewKanban.setToggleGroup(group);

        btnViewMonth.setSelected(true);
        group.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true);
                return;
            }
            if (newToggle == btnViewMonth) currentMode = ViewMode.MONTH;
            else if (newToggle == btnViewWeek) currentMode = ViewMode.WEEK;
            else if (newToggle == btnViewDay) currentMode = ViewMode.DAY;
            else if (newToggle == btnViewAgenda) currentMode = ViewMode.AGENDA;
            else if (newToggle == btnViewKanban) currentMode = ViewMode.KANBAN;
            renderCurrentView();
        });
    }

    private void setupNotificationToastHook() {
        notificationListener = notification -> Platform.runLater(() -> showToastBanner(notification));
        NotificationCenterService.getInstance().addListener(notificationListener);

        // O Navigator recarrega o FXML a cada navegação: ao sair da tela, solta o listener
        // para não acumular controllers antigos mostrando avisos.
        workspaceContainer.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                NotificationCenterService.getInstance().removeListener(notificationListener);
            }
        });
    }

    // ==================== NAVEGAÇÃO DE DATAS ====================

    @FXML
    private void handlePreviousPeriod() {
        selectedDate = switch (currentMode) {
            case MONTH -> selectedDate.minusMonths(1);
            case WEEK -> selectedDate.minusWeeks(1);
            case DAY, AGENDA, KANBAN -> selectedDate.minusDays(1);
        };
        renderCurrentView();
    }

    @FXML
    private void handleToday() {
        selectedDate = LocalDate.now();
        renderCurrentView();
    }

    @FXML
    private void handleNextPeriod() {
        selectedDate = switch (currentMode) {
            case MONTH -> selectedDate.plusMonths(1);
            case WEEK -> selectedDate.plusWeeks(1);
            case DAY, AGENDA, KANBAN -> selectedDate.plusDays(1);
        };
        renderCurrentView();
    }

    // ==================== CADASTROS ====================

    @FXML
    private void handleNewEvent() {
        openEventDialog(null, selectedDate);
    }

    @FXML
    private void handleNewTask() {
        openTaskDialog(null, selectedDate);
    }

    // ==================== RENDERIZAÇÃO POR MODO ====================

    /**
     * Envolve a visão num ScrollPane: se o conteúdo for mais alto que a janela, aparece uma barra de rolagem
     * em vez de o conteúdo aumentar a altura mínima do layout (o que cortava a barra lateral na visão mensal).
     */
    private ScrollPane scrollable(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("transparent-scroll");
        return scroll;
    }

    public void renderCurrentView() {
        updateHeaderLabels();
        try {
            Node viewNode = switch (currentMode) {
                case MONTH -> scrollable(buildMonthView());
                case WEEK -> scrollable(buildWeekView());
                case DAY -> buildDayView();
                case AGENDA -> buildAgendaView();
                case KANBAN -> buildKanbanView();
            };
            workspaceContainer.getChildren().setAll(viewNode);
        } catch (IOException ex) {
            showError("Erro ao carregar dados do calendário", ex.getMessage());
        }
    }

    private void updateHeaderLabels() {
        switch (currentMode) {
            case MONTH -> {
                String monthName = selectedDate.getMonth().getDisplayName(TextStyle.FULL, PT_BR);
                lblCurrentPeriod.setText(capitalize(monthName) + " " + selectedDate.getYear());
                lblSubtitle.setText("Visão Mensal • Eventos e prazos");
            }
            case WEEK -> {
                LocalDate start = CalendarService.startOfWeek(selectedDate);
                LocalDate end = start.plusDays(6);
                lblCurrentPeriod.setText("Semana de " + start.format(SHORT_DAY_FMT) + " a " + end.format(SHORT_DAY_FMT));
                lblSubtitle.setText("Visão Semanal");
            }
            case DAY -> {
                lblCurrentPeriod.setText(selectedDate.format(FULL_DATE_FMT));
                lblSubtitle.setText("Visão Diária • Linha do tempo e tarefas do dia");
            }
            case AGENDA -> {
                lblCurrentPeriod.setText("Agenda Cronológica");
                lblSubtitle.setText("Próximos compromissos, eventos e tarefas com prazo");
            }
            case KANBAN -> {
                lblCurrentPeriod.setText("Quadro de Tarefas");
                lblSubtitle.setText("Fluxo operacional • A Fazer, Em Andamento e Concluído");
            }
        }
    }

    // -------------------- 1. VISÃO MENSAL --------------------

    private Node buildMonthView() throws IOException {
        YearMonth ym = YearMonth.from(selectedDate);
        LocalDate gridStart = CalendarService.startOfMonthGrid(ym);
        LocalDate gridEnd = gridStart.plusDays(41);

        List<CalendarEvent> events = calendarService.getEventsBetween(gridStart, gridEnd);
        List<CalendarTask> tasks = calendarService.getAllTasks();

        GridPane grid = new GridPane();
        grid.getStyleClass().add("month-grid");
        grid.setHgap(4);
        grid.setVgap(4);

        for (int col = 0; col < 7; col++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        RowConstraints headerRc = new RowConstraints();
        headerRc.setMinHeight(28);
        headerRc.setMaxHeight(28);
        grid.getRowConstraints().add(headerRc);

        String[] weekDays = {"Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"};
        for (int col = 0; col < 7; col++) {
            Label dayHeader = new Label(weekDays[col]);
            dayHeader.getStyleClass().add("month-weekday-header");
            dayHeader.setMaxWidth(Double.MAX_VALUE);
            dayHeader.setAlignment(Pos.CENTER);
            grid.add(dayHeader, col, 0);
        }

        LocalDate today = LocalDate.now();
        for (int row = 0; row < 6; row++) {
            RowConstraints rc = new RowConstraints();
            rc.setVgrow(Priority.ALWAYS);
            rc.setMinHeight(64); // 6 linhas x 86 px + cabeçalho passavam da altura da janela
            grid.getRowConstraints().add(rc);

            for (int col = 0; col < 7; col++) {
                LocalDate cellDate = gridStart.plusDays(row * 7L + col);
                VBox cell = new VBox(4);
                cell.setPadding(new Insets(6));
                cell.getStyleClass().add("month-day-cell");

                if (!YearMonth.from(cellDate).equals(ym)) {
                    cell.getStyleClass().add("outside-month");
                }
                if (cellDate.equals(today)) {
                    cell.getStyleClass().add("today-cell");
                }
                if (cellDate.equals(selectedDate)) {
                    cell.getStyleClass().add("selected-day-cell");
                }

                Label num = new Label(String.valueOf(cellDate.getDayOfMonth()));
                num.getStyleClass().add("day-number");
                cell.getChildren().add(num);

                int shown = 0;
                for (CalendarEvent ev : events) {
                    if (!cellDate.isBefore(ev.getInicio().toLocalDate()) && !cellDate.isAfter(ev.getFim().toLocalDate())) {
                        if (shown < 3) {
                            Label chip = new Label(ev.getInicio().format(TIME_FMT) + " " + ev.getTitulo());
                            chip.getStyleClass().add("calendar-chip-event");
                            chip.setStyle("-category-color: " + ev.getCategoriaColor() + ";");
                            chip.setMaxWidth(Double.MAX_VALUE);
                            chip.setOnMouseClicked(e -> {
                                e.consume();
                                openEventDialog(ev, cellDate);
                            });
                            cell.getChildren().add(chip);
                        }
                        shown++;
                    }
                }

                for (CalendarTask task : tasks) {
                    if (cellDate.equals(task.getPrazoData()) && task.getStatus() != CalendarTask.Status.DONE) {
                        if (shown < 3) {
                            Label chip = new Label("✓ " + task.getTitulo());
                            chip.getStyleClass().add("calendar-chip-task");
                            chip.setMaxWidth(Double.MAX_VALUE);
                            chip.setOnMouseClicked(e -> {
                                e.consume();
                                openTaskDialog(task, cellDate);
                            });
                            cell.getChildren().add(chip);
                        }
                        shown++;
                    }
                }

                if (shown > 3) {
                    Label more = new Label("+" + (shown - 3) + " mais");
                    more.getStyleClass().add("more-items-label");
                    cell.getChildren().add(more);
                }

                cell.setOnMouseClicked(e -> {
                    selectedDate = cellDate;
                    if (e.getClickCount() == 2) {
                        btnViewDay.setSelected(true);
                    } else {
                        renderCurrentView();
                    }
                });

                grid.add(cell, col, row + 1);
            }
        }

        return grid;
    }

    // -------------------- 2. VISÃO SEMANAL --------------------

    private Node buildWeekView() throws IOException {
        LocalDate weekStart = CalendarService.startOfWeek(selectedDate);
        LocalDate weekEnd = weekStart.plusDays(6);

        List<CalendarEvent> events = calendarService.getEventsBetween(weekStart, weekEnd);
        List<CalendarTask> tasks = calendarService.getAllTasks();

        GridPane weekGrid = new GridPane();
        weekGrid.setHgap(8);

        for (int i = 0; i < 7; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            cc.setHgrow(Priority.ALWAYS);
            weekGrid.getColumnConstraints().add(cc);

            LocalDate day = weekStart.plusDays(i);
            VBox column = new VBox(8);
            column.setPadding(new Insets(10));
            column.getStyleClass().add("week-day-column");
            if (day.equals(LocalDate.now())) {
                column.getStyleClass().add("today-cell");
            }

            String dayTitle = capitalize(day.getDayOfWeek().getDisplayName(TextStyle.SHORT, PT_BR))
                    + " " + day.format(SHORT_DAY_FMT);
            Label header = new Label(dayTitle);
            header.getStyleClass().add("week-column-header");
            column.getChildren().add(header);

            for (CalendarEvent ev : events) {
                if (!day.isBefore(ev.getInicio().toLocalDate()) && !day.isAfter(ev.getFim().toLocalDate())) {
                    VBox card = new VBox(3);
                    card.setPadding(new Insets(8));
                    card.getStyleClass().add("week-event-card");
                    card.setStyle("-category-color: " + ev.getCategoriaColor() + ";");

                    Label time = new Label(ev.getFormattedTimeRange());
                    time.getStyleClass().add("meta-small");
                    Label title = new Label(ev.getTitulo());
                    title.getStyleClass().add("item-title-bold");
                    title.setWrapText(true);

                    card.getChildren().addAll(time, title);
                    card.setOnMouseClicked(e -> openEventDialog(ev, day));
                    column.getChildren().add(card);
                }
            }

            for (CalendarTask task : tasks) {
                if (day.equals(task.getPrazoData())) {
                    VBox card = new VBox(3);
                    card.setPadding(new Insets(8));
                    card.getStyleClass().add("week-task-card");

                    Label tag = new Label("Tarefa • " + task.getStatus().getLabel());
                    tag.getStyleClass().add("meta-small");
                    Label title = new Label(task.getTitulo());
                    title.getStyleClass().add("item-title-bold");
                    title.setWrapText(true);

                    card.getChildren().addAll(tag, title);
                    card.setOnMouseClicked(e -> openTaskDialog(task, day));
                    column.getChildren().add(card);
                }
            }

            ScrollPane scroll = new ScrollPane(column);
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.getStyleClass().add("transparent-scroll");
            GridPane.setVgrow(scroll, Priority.ALWAYS);
            weekGrid.add(scroll, i, 0);
        }

        return weekGrid;
    }

    // -------------------- 3. VISÃO DIÁRIA --------------------

    private Node buildDayView() throws IOException {
        List<CalendarEvent> dayEvents = calendarService.getEventsForDate(selectedDate);
        List<CalendarTask> dayTasks = calendarService.getTasksForDate(selectedDate);
        List<Reminder> upcomingReminders = calendarService.getUpcomingReminders(6);

        HBox root = new HBox(16);

        // Coluna esquerda: Grade horária do dia (06:00 às 23:00)
        VBox timeline = new VBox(4);
        timeline.setPadding(new Insets(8));

        for (int hour = 6; hour <= 23; hour++) {
            final int currentHour = hour;
            HBox slot = new HBox(12);
            slot.setPadding(new Insets(8, 10, 8, 10));
            slot.getStyleClass().add("day-hour-slot");
            slot.setAlignment(Pos.CENTER_LEFT);

            Label hourLabel = new Label(String.format("%02d:00", hour));
            hourLabel.getStyleClass().add("hour-gutter-label");
            hourLabel.setMinWidth(48);

            VBox slotContent = new VBox(4);
            HBox.setHgrow(slotContent, Priority.ALWAYS);

            for (CalendarEvent ev : dayEvents) {
                if (ev.getInicio().getHour() == currentHour) {
                    HBox evRow = new HBox(8);
                    evRow.setPadding(new Insets(6, 10, 6, 10));
                    evRow.getStyleClass().add("day-event-pill");
                    evRow.setStyle("-category-color: " + ev.getCategoriaColor() + ";");

                    Label title = new Label(ev.getFormattedTimeRange() + " — " + ev.getTitulo());
                    title.getStyleClass().add("day-event-title");
                    evRow.getChildren().add(title);
                    evRow.setOnMouseClicked(e -> {
                        e.consume();
                        openEventDialog(ev, selectedDate);
                    });
                    slotContent.getChildren().add(evRow);
                }
            }

            slot.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2) {
                    openEventDialogAtHour(selectedDate, currentHour);
                }
            });

            slot.getChildren().addAll(hourLabel, slotContent);
            timeline.getChildren().add(slot);
        }

        ScrollPane timelineScroll = new ScrollPane(timeline);
        timelineScroll.setFitToWidth(true);
        timelineScroll.getStyleClass().add("transparent-scroll");
        HBox.setHgrow(timelineScroll, Priority.ALWAYS);

        // Coluna direita: Tarefas do dia + Próximos Lembretes
        VBox sidePanel = new VBox(12);
        sidePanel.setPrefWidth(290);
        sidePanel.setMinWidth(290);
        sidePanel.setPadding(new Insets(12));
        sidePanel.getStyleClass().add("day-side-panel");

        Label lblDayTasks = new Label("Tarefas com prazo hoje (" + dayTasks.size() + ")");
        lblDayTasks.getStyleClass().add("section-heading");
        sidePanel.getChildren().add(lblDayTasks);

        if (dayTasks.isEmpty()) {
            Label empty = new Label("Nenhuma tarefa vence nesta data.");
            empty.getStyleClass().add("meta-small");
            sidePanel.getChildren().add(empty);
        } else {
            for (CalendarTask task : dayTasks) {
                sidePanel.getChildren().add(buildCompactTaskCard(task));
            }
        }

        Label lblReminders = new Label("Próximos Lembretes");
        lblReminders.getStyleClass().add("section-heading");
        VBox.setMargin(lblReminders, new Insets(12, 0, 0, 0));
        sidePanel.getChildren().add(lblReminders);

        if (upcomingReminders.isEmpty()) {
            Label empty = new Label("Nenhum lembrete pendente.");
            empty.getStyleClass().add("meta-small");
            sidePanel.getChildren().add(empty);
        } else {
            for (Reminder rem : upcomingReminders) {
                VBox remBox = new VBox(2);
                remBox.setPadding(new Insets(8));
                remBox.getStyleClass().add("reminder-mini-card");
                Label rTitle = new Label(rem.getTitulo());
                rTitle.getStyleClass().add("item-title-bold");
                Label rTime = new Label(rem.getFormattedTriggerTime() + " (" + rem.getOffsetLabel() + ")");
                rTime.getStyleClass().add("meta-small");
                remBox.getChildren().addAll(rTitle, rTime);
                sidePanel.getChildren().add(remBox);
            }
        }

        root.getChildren().addAll(timelineScroll, sidePanel);
        return root;
    }

    // -------------------- 4. VISÃO AGENDA CRONOLÓGICA --------------------

    private Node buildAgendaView() throws IOException {
        List<AgendaItem> items = calendarService.getChronologicalAgenda(LocalDate.now(), false);

        VBox container = new VBox(14);
        container.setPadding(new Insets(8, 12, 20, 12));

        if (items.isEmpty()) {
            Label empty = new Label("Nenhum compromisso futuro ou tarefa pendente na agenda.");
            empty.getStyleClass().add("empty-placeholder");
            container.getChildren().add(empty);
        } else {
            Map<String, List<AgendaItem>> grouped = new LinkedHashMap<>();
            LocalDate today = LocalDate.now();
            LocalDate tomorrow = today.plusDays(1);

            for (AgendaItem item : items) {
                String groupKey;
                if (item.date() == null) {
                    groupKey = "Tarefas sem prazo definido";
                } else if (item.date().isBefore(today)) {
                    groupKey = "Em atraso";
                } else if (item.date().equals(today)) {
                    groupKey = "Hoje • " + today.format(SHORT_DAY_FMT);
                } else if (item.date().equals(tomorrow)) {
                    groupKey = "Amanhã • " + tomorrow.format(SHORT_DAY_FMT);
                } else {
                    groupKey = capitalize(item.date().getDayOfWeek().getDisplayName(TextStyle.FULL, PT_BR))
                            + " • " + item.date().format(SHORT_DAY_FMT);
                }
                grouped.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(item);
            }

            for (Map.Entry<String, List<AgendaItem>> entry : grouped.entrySet()) {
                Label groupHeader = new Label(entry.getKey());
                groupHeader.getStyleClass().add("agenda-group-header");
                container.getChildren().add(groupHeader);

                for (AgendaItem item : entry.getValue()) {
                    HBox row = new HBox(12);
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(10, 14, 10, 14));
                    row.getStyleClass().add("agenda-item-row");

                    Region bar = new Region();
                    bar.setMinWidth(4);
                    bar.setPrefWidth(4);
                    bar.setMinHeight(34);
                    bar.getStyleClass().add("agenda-accent-bar");
                    bar.setStyle("-accent-color: " + item.accentColor() + ";");

                    VBox texts = new VBox(3);
                    Label title = new Label(item.title());
                    title.getStyleClass().add("item-title-bold");
                    Label sub = new Label(item.subtitle());
                    sub.getStyleClass().add("meta-small");
                    texts.getChildren().addAll(title, sub);
                    HBox.setHgrow(texts, Priority.ALWAYS);

                    Label badge = new Label(item.badgeText());
                    badge.getStyleClass().add("agenda-kind-badge");

                    row.getChildren().addAll(bar, texts, badge);
                    row.setOnMouseClicked(e -> {
                        if (item.kind() == AgendaItem.Kind.EVENT) {
                            openEventDialog(item.event(), item.date());
                        } else {
                            openTaskDialog(item.task(), item.date());
                        }
                    });
                    container.getChildren().add(row);
                }
            }
        }

        ScrollPane scroll = new ScrollPane(container);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("transparent-scroll");
        return scroll;
    }

    // -------------------- 5. VISÃO KANBAN (TAREFAS) --------------------

    private Node buildKanbanView() throws IOException {
        List<CalendarTask> allTasks = calendarService.getAllTasks();

        HBox board = new HBox(16);
        board.setPadding(new Insets(4, 0, 8, 0));

        for (CalendarTask.Status status : CalendarTask.Status.values()) {
            List<CalendarTask> columnTasks = allTasks.stream()
                    .filter(t -> t.getStatus() == status)
                    .toList();

            VBox column = new VBox(10);
            column.setPadding(new Insets(12));
            column.getStyleClass().add("kanban-column");
            HBox.setHgrow(column, Priority.ALWAYS);
            column.setMaxWidth(Double.MAX_VALUE);

            HBox colHeader = new HBox(8);
            colHeader.setAlignment(Pos.CENTER_LEFT);
            Label title = new Label(status.getLabel());
            title.getStyleClass().add("section-heading");
            Label count = new Label(String.valueOf(columnTasks.size()));
            count.getStyleClass().add("kanban-counter");
            colHeader.getChildren().addAll(title, count);

            VBox cardsList = new VBox(8);
            for (CalendarTask task : columnTasks) {
                cardsList.getChildren().add(buildKanbanCard(task));
            }

            ScrollPane colScroll = new ScrollPane(cardsList);
            colScroll.setFitToWidth(true);
            colScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            colScroll.getStyleClass().add("transparent-scroll");
            VBox.setVgrow(colScroll, Priority.ALWAYS);

            column.getChildren().addAll(colHeader, colScroll);
            board.getChildren().add(column);
        }

        return board;
    }

    private VBox buildKanbanCard(CalendarTask task) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(10, 12, 10, 12));
        card.getStyleClass().add("kanban-card");

        HBox topRow = new HBox(6);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label priorityBadge = new Label(task.getPriority().getLabel());
        priorityBadge.getStyleClass().add("priority-badge");
        priorityBadge.setStyle("-priority-color: " + task.getPriority().getColor() + ";");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnDelete = new Button("✕");
        btnDelete.getStyleClass().add("icon-subtle-btn");
        btnDelete.setOnAction(e -> {
            e.consume();
            deleteTaskWithConfirm(task);
        });
        topRow.getChildren().addAll(priorityBadge, spacer, btnDelete);

        Label title = new Label(task.getTitulo());
        title.getStyleClass().add("item-title-bold");
        title.setWrapText(true);

        card.getChildren().addAll(topRow, title);

        if (!task.getDescricao().isBlank()) {
            Label desc = new Label(task.getDescricao());
            desc.getStyleClass().add("meta-small");
            desc.setWrapText(true);
            card.getChildren().add(desc);
        }

        HBox bottomRow = new HBox(6);
        bottomRow.setAlignment(Pos.CENTER_LEFT);

        Label deadline = new Label(task.getFormattedDeadline());
        deadline.getStyleClass().add("meta-small");
        if (task.isOverdue(LocalDateTime.now())) {
            deadline.getStyleClass().add("overdue");
        }

        Region bSpacer = new Region();
        HBox.setHgrow(bSpacer, Priority.ALWAYS);

        if (task.getStatus() != CalendarTask.Status.TODO) {
            Button btnPrev = new Button("←");
            btnPrev.getStyleClass().add("kanban-move-btn");
            btnPrev.setOnAction(e -> {
                e.consume();
                moveTask(task, task.getStatus().previous());
            });
            bottomRow.getChildren().add(btnPrev);
        }

        bottomRow.getChildren().addAll(deadline, bSpacer);

        if (task.getStatus() != CalendarTask.Status.DONE) {
            Button btnNext = new Button("→");
            btnNext.getStyleClass().add("kanban-move-btn");
            btnNext.setOnAction(e -> {
                e.consume();
                moveTask(task, task.getStatus().next());
            });
            bottomRow.getChildren().add(btnNext);
        }

        card.getChildren().add(bottomRow);
        card.setOnMouseClicked(e -> openTaskDialog(task, task.getPrazoData()));
        return card;
    }

    private VBox buildCompactTaskCard(CalendarTask task) {
        VBox box = new VBox(4);
        box.setPadding(new Insets(8));
        box.getStyleClass().add("kanban-card");

        Label title = new Label(task.getTitulo());
        title.getStyleClass().add("item-title-bold");
        Label sub = new Label(task.getStatus().getLabel() + " • Prioridade " + task.getPriority().getLabel());
        sub.getStyleClass().add("meta-small");
        box.getChildren().addAll(title, sub);
        box.setOnMouseClicked(e -> openTaskDialog(task, task.getPrazoData()));
        return box;
    }

    private void moveTask(CalendarTask task, CalendarTask.Status targetStatus) {
        try {
            calendarService.moveTaskStatus(task, targetStatus);
            renderCurrentView();
        } catch (IOException ex) {
            showError("Erro ao mover tarefa", ex.getMessage());
        }
    }

    private void deleteTaskWithConfirm(CalendarTask task) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        Theme.apply(confirm);
        confirm.setTitle("Excluir Tarefa");
        confirm.setHeaderText("Excluir \"" + task.getTitulo() + "\"?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                calendarService.deleteTask(task.getId());
                renderCurrentView();
            } catch (IOException ex) {
                showError("Erro ao excluir tarefa", ex.getMessage());
            }
        }
    }

    // ==================== DIÁLOGOS DE EVENTO E TAREFA ====================

    private void openEventDialogAtHour(LocalDate date, int hour) {
        CalendarEvent draft = new CalendarEvent();
        draft.setInicio(date.atTime(hour, 0));
        draft.setFim(date.atTime(Math.min(23, hour + 1), 0));
        openEventDialog(draft, date);
    }

    private void openEventDialog(CalendarEvent existing, LocalDate defaultDate) {
        boolean isEdit = existing != null && existing.getId() != null;

        Dialog<ButtonType> dialog = new Dialog<>();
        Theme.apply(dialog);
        dialog.setTitle(isEdit ? "Editar Evento" : "Novo Evento");
        dialog.setHeaderText(isEdit ? "Atualizar compromisso e lembretes" : "Cadastrar compromisso com data, horário e lembretes");

        ButtonType saveBtnType = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        ButtonType deleteBtnType = new ButtonType("Excluir", ButtonBar.ButtonData.LEFT);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);
        if (isEdit) {
            dialog.getDialogPane().getButtonTypes().add(deleteBtnType);
        }

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(16));

        TextField txtTitle = new TextField(existing != null && existing.getTitulo() != null ? existing.getTitulo() : "");
        txtTitle.setPromptText("Ex.: Reunião técnica / Manutenção programada");

        DatePicker dpDate = new DatePicker(existing != null && existing.getInicio() != null
                ? existing.getInicio().toLocalDate()
                : defaultDate);

        TextField txtStart = new TextField(existing != null && existing.getInicio() != null
                ? existing.getInicio().toLocalTime().format(TIME_FMT)
                : "09:00");
        TextField txtEnd = new TextField(existing != null && existing.getFim() != null
                ? existing.getFim().toLocalTime().format(TIME_FMT)
                : "10:00");

        TextField txtLocal = new TextField(existing != null && existing.getLocal() != null ? existing.getLocal() : "");
        txtLocal.setPromptText("Opcional (ex.: Estúdio A / Meet)");

        TextArea txtDesc = new TextArea(existing != null && existing.getDescricao() != null ? existing.getDescricao() : "");
        txtDesc.setPrefRowCount(3);

        List<Integer> currentReminders = existing != null ? existing.getLembretesMinutosAntes() : List.of(15);
        CheckBox chkAtTime = new CheckBox("Na hora");
        CheckBox chk15m = new CheckBox("15 min antes");
        CheckBox chk1h = new CheckBox("1 hora antes");
        CheckBox chk1d = new CheckBox("1 dia antes");

        chkAtTime.setSelected(currentReminders.contains(0));
        chk15m.setSelected(currentReminders.contains(15));
        chk1h.setSelected(currentReminders.contains(60));
        chk1d.setSelected(currentReminders.contains(1440));

        HBox remindersBox = new HBox(10, chkAtTime, chk15m, chk1h, chk1d);

        form.addRow(0, new Label("Título:"), txtTitle);
        form.addRow(1, new Label("Data:"), dpDate);
        form.addRow(2, new Label("Início (HH:mm):"), txtStart);
        form.addRow(3, new Label("Término (HH:mm):"), txtEnd);
        form.addRow(4, new Label("Local:"), txtLocal);
        form.addRow(5, new Label("Lembretes:"), remindersBox);
        form.addRow(6, new Label("Observações:"), txtDesc);

        dialog.getDialogPane().setContent(form);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty()) return;

        if (isEdit && result.get() == deleteBtnType) {
            try {
                calendarService.deleteEvent(existing.getId());
                renderCurrentView();
            } catch (IOException ex) {
                showError("Erro ao excluir evento", ex.getMessage());
            }
            return;
        }

        if (result.get() == saveBtnType) {
            try {
                LocalDate date = dpDate.getValue() != null ? dpDate.getValue() : defaultDate;
                LocalTime startTime = LocalTime.parse(txtStart.getText().trim(), TIME_FMT);
                LocalTime endTime = LocalTime.parse(txtEnd.getText().trim(), TIME_FMT);

                List<Integer> selectedOffsets = new ArrayList<>();
                if (chkAtTime.isSelected()) selectedOffsets.add(0);
                if (chk15m.isSelected()) selectedOffsets.add(15);
                if (chk1h.isSelected()) selectedOffsets.add(60);
                if (chk1d.isSelected()) selectedOffsets.add(1440);

                calendarService.createOrUpdateEvent(
                        isEdit ? existing.getId() : null,
                        txtTitle.getText(),
                        txtDesc.getText(),
                        txtLocal.getText(),
                        "#2563EB",
                        date.atTime(startTime),
                        date.atTime(endTime),
                        selectedOffsets
                );
                renderCurrentView();
            } catch (Exception ex) {
                showError("Não foi possível salvar o evento", ex.getMessage());
            }
        }
    }

    private void openTaskDialog(CalendarTask existing, LocalDate defaultDate) {
        boolean isEdit = existing != null && existing.getId() != null;

        Dialog<ButtonType> dialog = new Dialog<>();
        Theme.apply(dialog);
        dialog.setTitle(isEdit ? "Editar Tarefa" : "Nova Tarefa");
        dialog.setHeaderText("Atividade operacional (Quadro Kanban • sem lembretes)");

        ButtonType saveBtnType = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(16));

        TextField txtTitle = new TextField(existing != null ? existing.getTitulo() : "");
        txtTitle.setPromptText("Ex.: Fazer Backup Wheatstone / Gravação est reserva");

        ComboBox<CalendarTask.Status> cmbStatus = new ComboBox<>();
        cmbStatus.getItems().setAll(CalendarTask.Status.values());
        cmbStatus.setValue(existing != null ? existing.getStatus() : CalendarTask.Status.TODO);

        ComboBox<CalendarTask.Priority> cmbPriority = new ComboBox<>();
        cmbPriority.getItems().setAll(CalendarTask.Priority.values());
        cmbPriority.setValue(existing != null ? existing.getPriority() : CalendarTask.Priority.MEDIUM);

        CheckBox chkHasDeadline = new CheckBox("Definir prazo");
        DatePicker dpDeadline = new DatePicker(existing != null && existing.getPrazoData() != null
                ? existing.getPrazoData()
                : defaultDate);
        TextField txtDeadlineTime = new TextField(existing != null && existing.getPrazoHora() != null
                ? existing.getPrazoHora().format(TIME_FMT)
                : "");
        txtDeadlineTime.setPromptText("HH:mm (opcional)");
        txtDeadlineTime.setPrefWidth(120);

        boolean hasDeadline = existing != null && existing.getPrazoData() != null;
        chkHasDeadline.setSelected(hasDeadline);
        dpDeadline.setDisable(!hasDeadline);
        txtDeadlineTime.setDisable(!hasDeadline);

        chkHasDeadline.selectedProperty().addListener((obs, o, selected) -> {
            dpDeadline.setDisable(!selected);
            txtDeadlineTime.setDisable(!selected);
        });

        HBox deadlineBox = new HBox(8, chkHasDeadline, dpDeadline, txtDeadlineTime);
        deadlineBox.setAlignment(Pos.CENTER_LEFT);

        TextArea txtDesc = new TextArea(existing != null ? existing.getDescricao() : "");
        txtDesc.setPrefRowCount(3);

        form.addRow(0, new Label("Tarefa:"), txtTitle);
        form.addRow(1, new Label("Coluna Kanban:"), cmbStatus);
        form.addRow(2, new Label("Prioridade:"), cmbPriority);
        form.addRow(3, new Label("Prazo:"), deadlineBox);
        form.addRow(4, new Label("Detalhes:"), txtDesc);

        dialog.getDialogPane().setContent(form);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == saveBtnType) {
            try {
                LocalDate deadlineDate = chkHasDeadline.isSelected() ? dpDeadline.getValue() : null;
                LocalTime deadlineTime = null;
                if (deadlineDate != null && !txtDeadlineTime.getText().isBlank()) {
                    deadlineTime = LocalTime.parse(txtDeadlineTime.getText().trim(), TIME_FMT);
                }

                calendarService.createOrUpdateTask(
                        isEdit ? existing.getId() : null,
                        txtTitle.getText(),
                        txtDesc.getText(),
                        cmbStatus.getValue(),
                        cmbPriority.getValue(),
                        deadlineDate,
                        deadlineTime
                );
                renderCurrentView();
            } catch (Exception ex) {
                showError("Não foi possível salvar a tarefa", ex.getMessage());
            }
        }
    }

    // ==================== TOAST DA CENTRAL DE NOTIFICAÇÕES ====================

    private void showToastBanner(AppNotification notification) {
        if (toastContainer == null) return;

        VBox toast = new VBox(4);
        toast.setPadding(new Insets(10, 14, 10, 14));
        toast.setMaxWidth(320);
        toast.getStyleClass().add("notification-toast");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label badge = new Label(notification.getSource().getLabel().toUpperCase());
        badge.getStyleClass().add("toast-source-badge");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button close = new Button("✕");
        close.getStyleClass().add("icon-subtle-btn");
        close.setOnAction(e -> toastContainer.getChildren().remove(toast));

        header.getChildren().addAll(badge, spacer, close);

        Label title = new Label(notification.getTitle());
        title.getStyleClass().add("item-title-bold");
        Label msg = new Label(notification.getMessage());
        msg.getStyleClass().add("meta-small");
        msg.setWrapText(true);

        toast.getChildren().addAll(header, title, msg);
        toastContainer.getChildren().add(toast);

        PauseTransition autoHide = new PauseTransition(Duration.seconds(8));
        autoHide.setOnFinished(e -> toastContainer.getChildren().remove(toast));
        autoHide.play();
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        Theme.apply(alert);
        alert.setTitle("Calendar");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) return "";
        return text.substring(0, 1).toUpperCase(PT_BR) + text.substring(1);
    }
}