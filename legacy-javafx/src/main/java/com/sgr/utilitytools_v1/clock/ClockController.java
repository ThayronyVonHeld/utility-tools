package com.sgr.utilitytools_v1.clock;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.ResourceBundle;


public class ClockController implements Initializable {

    private static final String ALARM_VIEW = "/com/sgr/utilitytools_v1/clock/alarm/alarmview.fxml";
    private static final String STOPWATCH_VIEW = "/com/sgr/utilitytools_v1/clock/stopwatch/stopwatch.fxml";
    private static final String TIMER_VIEW = "/com/sgr/utilitytools_v1/clock/timer/timer.fxml";

    @FXML private StackPane clockStackPane;
    @FXML private ToggleGroup clockTabs;
    @FXML private ToggleButton tabAlarm;
    @FXML private ToggleButton tabStopwatch;
    @FXML private ToggleButton tabTimer;

    private ToggleButton currentTab;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Clicar na aba já selecionada desmarcaria o botão: religa para sempre haver uma aba ativa.
        clockTabs.selectedToggleProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == null && oldTab != null) {
                oldTab.setSelected(true);
            }
        });
        showTab(tabAlarm, ALARM_VIEW);
    }

    @FXML
    private void loadAlarm() {
        showTab(tabAlarm, ALARM_VIEW);
    }

    @FXML
    private void loadStopwatch() {
        showTab(tabStopwatch, STOPWATCH_VIEW);
    }

    @FXML
    private void loadTimer() {
        showTab(tabTimer, TIMER_VIEW);
    }

    private void showTab(ToggleButton tab, String fxml) {
        tab.setSelected(true);
        if (tab == currentTab) {
            return; // já está nesta aba: não recarrega (e não perde o que estava na tela)
        }
        currentTab = tab;
        ClockNavigator.loadClockView(clockStackPane, fxml);
    }

}
