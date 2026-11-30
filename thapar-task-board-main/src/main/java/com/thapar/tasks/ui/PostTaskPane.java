package com.thapar.tasks.ui;

import com.thapar.tasks.dao.TaskDAO;
import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.exception.ValidationException;
import com.thapar.tasks.model.Task;
import com.thapar.tasks.util.Session;
import com.thapar.tasks.util.Validator;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/** Form to post a new task. */
public class PostTaskPane {

    private static final int MAX_DESC = 1000;

    private final MainView main;
    private final TaskDAO taskDAO = new TaskDAO();

    private final TextField title = new TextField();
    private final TextArea description = new TextArea();
    private final Label charCount = new Label("0 / " + MAX_DESC);
    private final ComboBox<String> category = new ComboBox<>();
    private final TextField pay = new TextField();
    private final CheckBox free = new CheckBox("Free / favour");
    private final DatePicker deadline = new DatePicker();

    public PostTaskPane(MainView main) {
        this.main = main;
    }

    public Parent getView() {
        title.setPromptText("e.g. Edit a 2-minute event video");
        description.setPromptText("What exactly do you need? Any files, tools or time constraints?");
        description.setWrapText(true);
        description.setPrefRowCount(6);
        category.getItems().addAll(Task.CATEGORIES);
        category.setPromptText("Choose a category");
        pay.setPromptText("Amount in ₹, e.g. 200");
        deadline.setValue(LocalDate.now().plusDays(3));
        charCount.getStyleClass().add("muted");

        // Listener: live character counter for the description
        description.textProperty().addListener((obs, oldText, newText) -> {
            charCount.setText(newText.length() + " / " + MAX_DESC);
            if (newText.length() > MAX_DESC) {
                if (!charCount.getStyleClass().contains("error-text")) {
                    charCount.getStyleClass().add("error-text");
                }
            } else {
                charCount.getStyleClass().remove("error-text");
            }
        });

        // Listener: ticking "Free" disables the pay box
        free.selectedProperty().addListener((obs, wasFree, isFree) -> {
            pay.setDisable(isFree);
            if (isFree) pay.clear();
        });

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        form.addRow(0, UiUtil.fieldLabel("Title"), title);
        form.addRow(1, UiUtil.fieldLabel("Description"), new VBox(4, description, charCount));
        form.addRow(2, UiUtil.fieldLabel("Category"), category);
        form.addRow(3, UiUtil.fieldLabel("Pay"), new HBox(12, pay, free));
        form.addRow(4, UiUtil.fieldLabel("Deadline"), deadline);
        title.setPrefWidth(480);

        Button post = new Button("Post task");
        post.getStyleClass().add("primary");
        post.setOnAction(e -> handlePost());
        Button clear = new Button("Clear");
        clear.setOnAction(e -> clearForm());

        VBox card = new VBox(16, form, new HBox(10, post, clear));
        card.getStyleClass().add("card");
        card.setMaxWidth(720);

        VBox page = new VBox(14,
            UiUtil.pageTitle("Post a task"),
            UiUtil.muted("Describe what you need. Students with matching skills will apply."),
            card);
        page.getStyleClass().add("content");
        return page;
    }

    private void handlePost() {
        try {
            Task t = new Task();
            t.setPosterId(Session.getUser().getId());
            t.setTitle(Validator.requireLength(title.getText(), "Title", 5, 100));
            t.setDescription(Validator.requireLength(description.getText(), "Description", 10, MAX_DESC));
            t.setCategory(Validator.requireText(category.getValue(), "Category"));
            if (free.isSelected()) {
                t.setPay("Free / favour");
            } else {
                t.setPay("₹" + Validator.positiveAmount(pay.getText()));
            }
            t.setDeadline(Validator.futureDate(deadline.getValue()));

            taskDAO.create(t);
            Alerts.info("Posted", "Your task is live. You'll see applicants under 'My tasks'.");
            main.showMyTasks();
        } catch (ValidationException ex) {
            Alerts.warn(ex.getMessage());
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }

    private void clearForm() {
        title.clear();
        description.clear();
        category.setValue(null);
        pay.clear();
        free.setSelected(false);
        deadline.setValue(LocalDate.now().plusDays(3));
    }
}
