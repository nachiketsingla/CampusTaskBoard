package com.thapar.tasks;

import com.thapar.tasks.ui.LoginView;
import com.thapar.tasks.ui.MainView;
import com.thapar.tasks.ui.RegisterView;
import com.thapar.tasks.util.AppLogger;
import com.thapar.tasks.util.Config;
import com.thapar.tasks.util.DBUtil;
import com.thapar.tasks.util.DemoData;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.logging.Logger;

/**
 * JavaFX application. Lifecycle: init() -> start() -> stop().
 * Keeps the one primary Stage and swaps the Scene's root to change screens.
 */
public class MainApp extends Application {

    private static Stage stage;
    private static Scene scene;
    private static Logger log;
    private static boolean darkMode;

    public static void main(String[] args) {
        launch(args);
    }

    /** Runs before the window exists: load config, logging and the database. */
    @Override
    public void init() {
        Config.load();
        AppLogger.setup();
        log = AppLogger.get();
        DBUtil.init();
        if (Config.getBoolean("seed.demo")) {
            DemoData.seedIfEmpty();
        }
        log.info("Application initialised");
    }

    /** Builds the window. */
    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle(Config.get("app.title"));
        stage.setMinWidth(980);
        stage.setMinHeight(640);

        scene = new Scene(new javafx.scene.layout.Pane(), 1150, 720);
        scene.getStylesheets().add(MainApp.class.getResource("/style.css").toExternalForm());
        stage.setScene(scene);

        // A remembered account only helps prefill the sign-in form. It never signs in automatically.
        showLogin();
        stage.show();
    }

    /** Runs when the window is closed. */
    @Override
    public void stop() {
        log.info("Application closed");
    }

    public static Stage getStage() {
        return stage;
    }

    public static void showLogin() {
        setRoot(new LoginView().getView());
    }

    public static void showRegister() {
        setRoot(new RegisterView().getView());
    }

    public static void showMain() {
        setRoot(new MainView().getView());
    }

    public static void toggleTheme() {
        darkMode = !darkMode;
        if (scene.getRoot() != null) {
            if (darkMode) scene.getRoot().getStyleClass().add("dark-theme");
            else scene.getRoot().getStyleClass().remove("dark-theme");
        }
    }

    public static boolean isDarkMode() { return darkMode; }

    private static void setRoot(Parent root) {
        if (darkMode) root.getStyleClass().add("dark-theme");
        scene.setRoot(root);
    }
}
