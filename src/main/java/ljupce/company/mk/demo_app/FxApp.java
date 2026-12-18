package ljupce.company.mk.demo_app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX прозорецот. Не се стартува директно – стартувај MainApplication или Launcher.
 * (Класа што наследува Application не може да биде главна класа кога JavaFX е од Maven на нов JDK.)
 */
public class FxApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(FxApp.class.getResource("main-view.fxml"));
        Scene scene = new Scene(loader.load(), 1150, 760);
        scene.getStylesheets().add(FxApp.class.getResource("style.css").toExternalForm());
        MainController controller = loader.getController();
        controller.setStage(stage);
        stage.setTitle("УЈП ППФ – Excel во XML (аконтативна пресметка)");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
    }
}
