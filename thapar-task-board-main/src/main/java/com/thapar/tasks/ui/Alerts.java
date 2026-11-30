package com.thapar.tasks.ui;

import com.thapar.tasks.MainApp;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.util.Optional;

/** Small helpers for JavaFX alert dialogs (user feedback). */
public final class Alerts {

    private Alerts() { }

    public static void info(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    public static void warn(String message) {
        show(Alert.AlertType.WARNING, "Please check", message);
    }

    public static void error(String title, String message) {
        show(Alert.AlertType.ERROR, title, message);
    }

    /** Yes/No question. Returns true if the user pressed OK. */
    public static boolean confirm(String title, String message) {
        Alert alert = build(Alert.AlertType.CONFIRMATION, title, message);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    private static void show(Alert.AlertType type, String title, String message) {
        build(type, title, message).showAndWait();
    }

    private static Alert build(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        if (MainApp.getStage() != null && MainApp.getStage().isShowing()) {
            alert.initOwner(MainApp.getStage());
        }
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        return alert;
    }
}
