module com.sgr.utilitytools_v1 {

    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires javafx.graphics;
    requires java.desktop;
    requires javafx.swing;
    requires org.apache.pdfbox;

    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fontawesome6;
    requires javafx.base;

    opens com.sgr.utilitytools_v1.app to javafx.fxml;
    opens com.sgr.utilitytools_v1.dashboard to javafx.fxml;
    opens com.sgr.utilitytools_v1.clock to javafx.fxml;
    opens com.sgr.utilitytools_v1.clock.stopwatch to javafx.fxml;
    opens com.sgr.utilitytools_v1.clock.alarm to javafx.fxml;
    opens com.sgr.utilitytools_v1.clock.timer to javafx.fxml;
    opens com.sgr.utilitytools_v1.phonescontacts to javafx.fxml;
    opens com.sgr.utilitytools_v1.passwordsafe to javafx.fxml;
<<<<<<< HEAD
=======
    opens com.sgr.utilitytools_v1.documents to javafx.fxml;
    opens com.sgr.utilitytools_v1.calendar to javafx.fxml;
>>>>>>> teste

    exports com.sgr.utilitytools_v1.app;
}
