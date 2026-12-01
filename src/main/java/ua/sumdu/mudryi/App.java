package ua.sumdu.mudryi;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ua.sumdu.mudryi.db.ConnectionManager;
import ua.sumdu.mudryi.ui.LoginView;
import ua.sumdu.mudryi.ui.MainView;

/**
 * JavaFX-застосунок «Облік підрозділів та працівників» (курсова робота, варіант 4).
 * Спочатку показує вікно підключення до БД, після успішного входу — головне вікно.
 */
public class App extends Application {

    public static final String TITLE = "Облік підрозділів та працівників";
    public static final String STYLESHEET = "/styles.css";

    private Stage stage;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        showLogin();
        stage.show();
    }

    public void showLogin() {
        LoginView login = new LoginView(this::showMain);
        Scene scene = new Scene(login.getRoot(), 460, 420);
        scene.getStylesheets().add(App.class.getResource(STYLESHEET).toExternalForm());
        stage.setTitle(TITLE + " — підключення до БД");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.centerOnScreen();
    }

    public void showMain(ConnectionManager connectionManager) {
        MainView main = new MainView(stage, connectionManager, this::showLogin);
        Scene scene = new Scene(main.getRoot(), 1200, 720);
        scene.getStylesheets().add(App.class.getResource(STYLESHEET).toExternalForm());
        stage.setTitle(TITLE + " — " + connectionManager.getUser() + "@" + connectionManager.getUrl());
        stage.setScene(scene);
        stage.setResizable(true);
        stage.setMinWidth(960);
        stage.setMinHeight(600);
        stage.centerOnScreen();
    }

    public Stage getStage() {
        return stage;
    }
}
