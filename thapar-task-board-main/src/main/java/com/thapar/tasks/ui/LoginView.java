package com.thapar.tasks.ui;

import com.thapar.tasks.MainApp;
import com.thapar.tasks.dao.UserDAO;
import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.exception.ValidationException;
import com.thapar.tasks.model.User;
import com.thapar.tasks.util.AppLogger;
import com.thapar.tasks.util.Config;
import com.thapar.tasks.util.Session;
import com.thapar.tasks.util.SessionStore;
import com.thapar.tasks.util.Validator;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Optional;

public class LoginView {

    private final UserDAO userDAO = new UserDAO();

    private final TextField email = new TextField();
    private final PasswordField password = new PasswordField();
    private final CheckBox remember = new CheckBox("Remember email on this device");

    public Parent getView() {
        Label title = new Label("Welcome back");
        title.getStyleClass().add("app-title");
        Label sub = UiUtil.muted("Sign in to discover talented people and get great work moving.");

        email.setPromptText("you" + Config.get("allowed.domain"));
        password.setPromptText("Password");

        Optional<User> rememberedUser = SessionStore.load();
        Label savedAccount = new Label();
        Button useSavedEmail = new Button("Use saved email");
        savedAccount.setVisible(rememberedUser.isPresent());
        savedAccount.setManaged(rememberedUser.isPresent());
        useSavedEmail.setVisible(rememberedUser.isPresent());
        useSavedEmail.setManaged(rememberedUser.isPresent());
        if (rememberedUser.isPresent()) {
            String rememberedEmail = rememberedUser.get().getEmail();
            savedAccount.setText("Saved account: " + rememberedEmail);
            savedAccount.getStyleClass().add("muted");
            useSavedEmail.setOnAction(e -> {
                email.setText(rememberedEmail);
                password.requestFocus();
            });
            // Clicking an empty email box offers the saved account, but never fills a password.
            email.setOnMouseClicked(e -> {
                if (email.getText().isBlank()) {
                    email.setText(rememberedEmail);
                    password.requestFocus();
                }
            });
        }

        Button login = new Button("Log in");
        login.getStyleClass().add("primary");
        login.setDefaultButton(true);              // Enter key presses it
        login.setMaxWidth(Double.MAX_VALUE);
        login.setOnAction(e -> handleLogin());

        Hyperlink register = new Hyperlink("New here? Create an account");
        register.setOnAction(e -> MainApp.showRegister());

        VBox card = new VBox(10,
            title, sub,
            UiUtil.fieldLabel("College email"), email,
            UiUtil.fieldLabel("Password"), password,
            remember, savedAccount, useSavedEmail, login, register);
        card.getStyleClass().add("card");
        card.setMaxWidth(400);
        card.setMaxHeight(VBox.USE_PREF_SIZE);

        StackPane root = new StackPane(card);
        root.getStyleClass().add("auth-bg");
        return root;
    }

    private void handleLogin() {
        try {
            String e = Validator.requireText(email.getText(), "Email").toLowerCase();
            String p = Validator.requireText(password.getText(), "Password");

            Optional<User> user = userDAO.login(e, p);
            if (user.isEmpty()) {
                Alerts.error("Login failed", "Wrong email or password.");
                password.clear();
                return;
            }

            Session.login(user.get());
            if (remember.isSelected()) {
                SessionStore.save(user.get());
            } else {
                SessionStore.clear();
            }
            AppLogger.get().info("Login: " + e);
            MainApp.showMain();
        } catch (ValidationException ex) {
            Alerts.warn(ex.getMessage());
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }
}
