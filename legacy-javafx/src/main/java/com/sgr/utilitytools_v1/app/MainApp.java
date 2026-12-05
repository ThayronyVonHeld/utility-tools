package com.sgr.utilitytools_v1.app;

import com.sgr.utilitytools_v1.calendar.CalendarService;
import com.sgr.utilitytools_v1.util.AppPaths;
import com.sgr.utilitytools_v1.util.Theme;
import com.sgr.utilitytools_v1.util.WindowControls;
import com.sgr.utilitytools_v1.util.WindowResizeHelper;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.InputStream;

public class MainApp extends Application {

    private static final System.Logger LOG = System.getLogger(MainApp.class.getName());

    private static final String TITLE = "UtilityTools - Central Técnica";
    private static final String ICON = "/com/sgr/utilitytools_v1/app/icon.png";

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
        Theme.apply(scene);

        mainStage.setScene(scene);

        // Mesmo sem barra de título nativa, o título e o ícone aparecem na barra de tarefas e no Alt+Tab.
        mainStage.setTitle(TITLE);
        try (InputStream icon = MainApp.class.getResourceAsStream(ICON)) {
            if (icon != null) {
                mainStage.getIcons().add(new Image(icon));
            }
        } catch (java.io.IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Não foi possível carregar o ícone do app", e);
        }

        mainStage.setMinWidth(900);
        mainStage.setMinHeight(600);

        mainStage.setResizable(true);

        new WindowResizeHelper(mainStage, scene);
        // Só a barra superior move a janela (antes, arrastar em qualquer lugar da tela movia tudo).
        Node topBar = (Node) loader.getNamespace().get("topBar");
        WindowControls.enableDrag(mainStage, topBar);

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
