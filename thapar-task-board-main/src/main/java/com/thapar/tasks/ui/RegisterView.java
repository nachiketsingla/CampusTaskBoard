package com.thapar.tasks.ui;

import com.thapar.tasks.MainApp;
import com.thapar.tasks.dao.UserDAO;
import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.exception.ValidationException;
import com.thapar.tasks.util.Config;
import com.thapar.tasks.util.Validator;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class RegisterView {

    private final UserDAO userDAO = new UserDAO();

    private final TextField name = new TextField();
    private final TextField email = new TextField();
    private final PasswordField password = new PasswordField();
    private final PasswordField confirm = new PasswordField();
    private final TextField skills = new TextField();

    public Parent getView() {
        Label title = new Label("Create your account");
        title.getStyleClass().add("app-title");
        Label sub = UiUtil.muted("Only " + Config.get("allowed.domain") + " emails can join.");

        email.setPromptText("you" + Config.get("allowed.domain"));
        skills.setPromptText("e.g. java, video editing, arduino");

        // GridPane: labels in column 0, inputs in column 1
        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, UiUtil.fieldLabel("Full name"), name);
        form.addRow(1, UiUtil.fieldLabel("College email"), email);
        form.addRow(2, UiUtil.fieldLabel("Password"), password);
        form.addRow(3, UiUtil.fieldLabel("Confirm password"), confirm);
        form.addRow(4, UiUtil.fieldLabel("Your skills"), skills);
        name.setPrefWidth(260);

        Button create = new Button("Create account");
        create.getStyleClass().add("primary");
        create.setDefaultButton(true);
        create.setOnAction(e -> handleRegister());

        Hyperlink back = new Hyperlink("Already have an account? Log in");
        back.setOnAction(e -> MainApp.showLogin());

        VBox card = new VBox(14, title, sub, form, new HBox(10, create), back,
            UiUtil.muted("Tip: separate skills with commas. They are used to show tasks that match you."));
        card.getStyleClass().add("card");
        card.setMaxWidth(470);
        card.setMaxHeight(VBox.USE_PREF_SIZE);

        StackPane root = new StackPane(card);
        root.getStyleClass().add("auth-bg");
        return root;
    }

    private void handleRegister() {
        try {
            String n = Validator.requireLength(name.getText(), "Name", 2, 60);
            String e = Validator.campusEmail(email.getText());
            Validator.password(password.getText(), confirm.getText());
            String s = skills.getText() == null ? "" : skills.getText().trim();

            if (userDAO.emailExists(e)) {
                throw new ValidationException("An account with this email already exists.");
            }
            userDAO.register(n, e, password.getText(), s);
            Alerts.info("Welcome!", "Account created. You can log in now.");
            MainApp.showLogin();
        } catch (ValidationException ex) {
            Alerts.warn(ex.getMessage());
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }
}
