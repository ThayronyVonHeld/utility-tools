package com.sgr.utilitytools_v1.app;

import com.sgr.utilitytools_v1.calendar.CalendarService;
import com.sgr.utilitytools_v1.util.AppPaths;
import com.sgr.utilitytools_v1.util.WindowResizeHelper;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class MainApp extends Application {

    @Override
    public void init() {
        // Versões antigas guardavam dados em ~/.utilitytools e ~/.utility-tools: move para a pasta única
        // <Documentos>/UtilityTools antes de qualquer serviço abrir seus arquivos.
        AppPaths.migrateLegacyData();
    }

    @Override
    public void start(Stage mainStage) throws Exception {

        mainStage.initStyle(StageStyle.UNDECORATED);

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/sgr/utilitytools_v1/main/main.fxml")
        );

        Parent root = loader.load();

        Scene scene = new Scene(root, 1024, 600);

        mainStage.setScene(scene);

        mainStage.setMinWidth(900);
        mainStage.setMinHeight(600);

        mainStage.setResizable(true);

        new WindowResizeHelper(mainStage, scene);
        WindowResizeHelper.enableWindowDrag(mainStage, scene);
        mainStage.show();
    }

    @Override
    public void stop() {
        CalendarService.getInstance().stopReminderScheduler();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
