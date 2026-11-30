package com.thapar.tasks.ui;

import com.thapar.tasks.MainApp;
import com.thapar.tasks.dao.ApplicationDAO;
import com.thapar.tasks.dao.TaskDAO;
import com.thapar.tasks.dao.CollaborationDAO;
import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.exception.ValidationException;
import com.thapar.tasks.model.Application;
import com.thapar.tasks.model.Task;
import com.thapar.tasks.model.User;
import com.thapar.tasks.util.Session;
import com.thapar.tasks.util.Validator;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ListView;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;
import java.util.Optional;

/**
 * Separate window (Stage) for one task.
 *  - If I posted it: list of applicants + Accept / Mark completed / Delete.
 *  - Otherwise: apply form, or my application status.
 */
public class TaskDetailDialog {

    private final Task task;
    private final User me = Session.getUser();
    private final Stage stage = new Stage();
    private final TaskDAO taskDAO = new TaskDAO();
    private final ApplicationDAO appDAO = new ApplicationDAO();
    private final CollaborationDAO collaborationDAO = new CollaborationDAO();

    public TaskDetailDialog(Task task) {
        this.task = task;
    }

    public void showAndWait() {
        VBox body = new VBox(14);
        body.getStyleClass().add("content");
        body.getChildren().add(buildDetails());

        boolean isOwner = task.getPosterId() == me.getId();
        if (isOwner) {
            body.getChildren().add(buildOwnerSection());
        } else {
            body.getChildren().add(buildApplicantSection());
        }
        if (isOwner || (task.getAssignedTo() != null && task.getAssignedTo() == me.getId())) {
            body.getChildren().add(buildCollaborationSection(isOwner));
        }

        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);

        Scene scene = new Scene(scroll, 760, isOwner ? 640 : 620);
        scene.getStylesheets().add(MainApp.class.getResource("/style.css").toExternalForm());

        stage.setTitle(task.getTitle());
        stage.initOwner(MainApp.getStage());
        stage.initModality(Modality.APPLICATION_MODAL);   // blocks the main window until closed
        stage.setScene(scene);
        stage.showAndWait();
    }

    // ---------------- task information ----------------

    private Node buildDetails() {
        Label title = UiUtil.pageTitle(task.getTitle());
        title.setWrapText(true);

        HBox meta = new HBox(10,
            UiUtil.badge(task.getStatus()),
            chip(task.getCategory()),
            chip(task.getPay()),
            chip("Due " + task.getDeadline() + " (" + task.getDaysLeftText() + ")"));

        Label desc = new Label(task.getDescription());
        desc.setWrapText(true);
        desc.getStyleClass().add("description");

        Label poster = UiUtil.muted("Posted by " + task.getPosterName() + " · " + task.getApplicantCount() + " applicant(s)");

        VBox box = new VBox(10, title, meta, desc, poster);
        if (task.getAssignedName() != null) {
            box.getChildren().add(UiUtil.muted("Assigned to " + task.getAssignedName()));
        }
        box.getStyleClass().add("card");
        return box;
    }

    private Label chip(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("chip");
        return l;
    }

    // ---------------- poster's view ----------------

    private Node buildOwnerSection() {
        TableView<Application> applicants = new TableView<>();
        applicants.getColumns().add(UiUtil.<Application, String>column("Name", "applicantName", 120));
        applicants.getColumns().add(UiUtil.<Application, String>column("Email", "applicantEmail", 150));
        applicants.getColumns().add(UiUtil.<Application, String>column("Skills", "applicantSkills", 140));
        applicants.getColumns().add(UiUtil.<Application, String>column("Available", "availability", 120));
        applicants.getColumns().add(UiUtil.<Application>statusColumn("Status", "status"));
        applicants.setPlaceholder(UiUtil.muted("No applicants yet."));
        applicants.setPrefHeight(180);
        applicants.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        try {
            applicants.getItems().setAll(appDAO.findByTask(task.getId()));
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }

        // Selecting a row shows that applicant's full message
        Label message = UiUtil.muted("Select an applicant to read their message.");
        applicants.getSelectionModel().selectedItemProperty().addListener((obs, oldApp, app) -> {
            if (app != null) {
                message.setText("\"" + app.getMessage() + "\"  -  " + app.getApplicantName());
            }
        });

        Button accept = new Button("Accept selected applicant");
        accept.getStyleClass().add("primary");
        accept.setDisable(!Task.OPEN.equals(task.getStatus()));
        accept.setOnAction(e -> acceptApplicant(applicants.getSelectionModel().getSelectedItem()));

        Button complete = new Button("Mark as completed");
        complete.setDisable(!Task.ASSIGNED.equals(task.getStatus()));
        complete.setOnAction(e -> markCompleted());

        Button delete = new Button("Delete task");
        delete.getStyleClass().add("danger");
        delete.setDisable(!Task.OPEN.equals(task.getStatus()));
        delete.setOnAction(e -> deleteTask());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(10, accept, complete, spacer, delete);

        VBox box = new VBox(10, UiUtil.fieldLabel("Applicants"), applicants, message, actions);
        box.getStyleClass().add("card");
        return box;
    }

    private void acceptApplicant(Application app) {
        if (app == null) {
            Alerts.warn("Select an applicant first.");
            return;
        }
        if (!Alerts.confirm("Accept applicant",
                "Accept " + app.getApplicantName() + "? All other applicants will be rejected.")) {
            return;
        }
        try {
            if (appDAO.accept(app.getId(), me.getId())) {
                Alerts.info("Assigned", "Task assigned to " + app.getApplicantName()
                        + ". Contact them at " + app.getApplicantEmail());
                stage.close();
            } else {
                Alerts.warn("This task is no longer open.");
            }
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }

    private void markCompleted() {
        try {
            if (taskDAO.markCompleted(task.getId(), me.getId())) {
                Alerts.info("Done", "Task marked as completed.");
                stage.close();
            }
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }

    private void deleteTask() {
        if (!Alerts.confirm("Delete task", "Delete this task and all its applications? This can't be undone.")) {
            return;
        }
        try {
            if (taskDAO.delete(task.getId(), me.getId())) {
                Session.removeRecent(task.getId());
                stage.close();
            } else {
                Alerts.warn("Only open tasks can be deleted.");
            }
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }

    // ---------------- other students' view ----------------

    private Node buildApplicantSection() {
        Optional<Application> mine;
        try {
            mine = appDAO.findMine(task.getId(), me.getId());
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
            mine = Optional.empty();
        }

        VBox box = new VBox(10);
        box.getStyleClass().add("card");

        if (mine.isPresent()) {
            Application a = mine.get();
            box.getChildren().add(new HBox(10, UiUtil.fieldLabel("Your application"), UiUtil.badge(a.getStatus())));
            box.getChildren().add(UiUtil.muted("You wrote: \"" + a.getMessage() + "\""));
            if (Application.ACCEPTED.equals(a.getStatus())) {
                box.getChildren().add(new Label("You got it! Contact " + task.getPosterName()
                        + " at " + task.getPosterEmail()));
            } else if (Application.PENDING.equals(a.getStatus())) {
                Button withdraw = new Button("Withdraw application");
                withdraw.getStyleClass().add("danger");
                withdraw.setOnAction(e -> {
                    if (Alerts.confirm("Withdraw", "Withdraw your application?")) {
                        appDAO.withdraw(a.getId(), me.getId());
                        stage.close();
                    }
                });
                box.getChildren().add(withdraw);
            }
            return box;
        }

        if (!Task.OPEN.equals(task.getStatus()) || task.isExpired()) {
            box.getChildren().add(UiUtil.muted("This task is not accepting applications any more."));
            return box;
        }

        TextArea message = new TextArea();
        message.setPromptText("Why are you a good fit? Mention relevant skills or past work.");
        message.setWrapText(true);
        message.setPrefRowCount(4);
        TextField availability = new TextField();
        availability.setPromptText("e.g. Weekdays after 5 pm, done by Friday");

        Button apply = new Button("Apply");
        apply.getStyleClass().add("primary");
        apply.setOnAction(e -> {
            try {
                String m = Validator.requireLength(message.getText(), "Message", 10, 500);
                String av = Validator.requireLength(availability.getText(), "Availability", 3, 100);
                appDAO.apply(task.getId(), me.getId(), m, av);
                Alerts.info("Applied", "Application sent! Track it under 'My applications'.");
                stage.close();
            } catch (ValidationException ex) {
                Alerts.warn(ex.getMessage());
            } catch (DataAccessException ex) {
                Alerts.error("Database error", ex.getMessage());
            }
        });

        List<Node> parts = List.of(
            UiUtil.fieldLabel("Apply for this task"),
            UiUtil.muted("Your skills: " + (me.getSkills() == null || me.getSkills().isEmpty() ? "not added" : me.getSkills())),
            UiUtil.fieldLabel("Message"), message,
            UiUtil.fieldLabel("Availability"), availability,
            apply);
        box.getChildren().addAll(parts);
        return box;
    }

    /** Private workspace unlocked for the poster and accepted student. */
    private Node buildCollaborationSection(boolean isOwner) {
        VBox box = new VBox(12);
        box.getStyleClass().add("card");

        Label heading = UiUtil.fieldLabel("Collaboration space");
        Label hint = UiUtil.muted("Private chat, delivery progress and post-task feedback stay with this task.");

        ListView<String> chat = new ListView<>();
        chat.setPrefHeight(145);
        chat.getItems().setAll(collaborationDAO.messages(task.getId()));
        chat.setPlaceholder(UiUtil.muted("No messages yet. Start the conversation."));
        TextField draft = new TextField();
        draft.setPromptText("Write a message…");
        Button send = new Button("Send");
        send.getStyleClass().add("primary");
        send.setOnAction(e -> {
            String text = draft.getText() == null ? "" : draft.getText().trim();
            if (text.isEmpty()) return;
            collaborationDAO.message(task.getId(), me.getId(), text);
            draft.clear(); chat.getItems().setAll(collaborationDAO.messages(task.getId()));
        });
        HBox messageComposer = new HBox(10, draft, send);
        HBox.setHgrow(draft, Priority.ALWAYS);

        ListView<String> updates = new ListView<>();
        updates.setPrefHeight(115);
        updates.getItems().setAll(collaborationDAO.progress(task.getId()));
        updates.setPlaceholder(UiUtil.muted("Progress updates will appear here."));
        VBox progressBox = new VBox(7, UiUtil.fieldLabel("Progress"), updates);
        if (!isOwner && Task.ASSIGNED.equals(task.getStatus())) {
            Slider amount = new Slider(0, 100, 50);
            amount.setShowTickLabels(true); amount.setShowTickMarks(true); amount.setMajorTickUnit(25);
            TextField note = new TextField(); note.setPromptText("What did you complete or need next?");
            Button share = new Button("Share update");
            share.setOnAction(e -> {
                String text = note.getText() == null ? "" : note.getText().trim();
                if (text.isEmpty()) { Alerts.warn("Add a short progress note first."); return; }
                collaborationDAO.progress(task.getId(), me.getId(), text, (int) amount.getValue());
                note.clear(); updates.getItems().setAll(collaborationDAO.progress(task.getId()));
            });
            progressBox.getChildren().addAll(amount, note, share);
        }

        ListView<String> reviews = new ListView<>();
        reviews.setPrefHeight(95);
        reviews.getItems().setAll(collaborationDAO.reviews(task.getId()));
        reviews.setPlaceholder(UiUtil.muted("Reviews become available when the task is complete."));
        VBox reviewBox = new VBox(7, UiUtil.fieldLabel("Reviews"), reviews);
        if (Task.COMPLETED.equals(task.getStatus())) {
            ComboBox<String> stars = new ComboBox<>();
            stars.getItems().addAll("5 — Excellent", "4 — Great", "3 — Good", "2 — Needs work", "1 — Poor");
            stars.setValue("5 — Excellent");
            TextField reviewText = new TextField(); reviewText.setPromptText("Leave fair, helpful feedback");
            Button submit = new Button("Submit review");
            submit.setOnAction(e -> {
                String text = reviewText.getText() == null ? "" : reviewText.getText().trim();
                if (text.isEmpty()) { Alerts.warn("Write a short review first."); return; }
                try { collaborationDAO.review(task.getId(), me.getId(), Integer.parseInt(stars.getValue().substring(0, 1)), text); }
                catch (com.thapar.tasks.exception.DataAccessException ex) { Alerts.warn("You have already reviewed this task."); return; }
                reviewText.clear(); reviews.getItems().setAll(collaborationDAO.reviews(task.getId()));
            });
            reviewBox.getChildren().addAll(stars, reviewText, submit);
        }
        box.getChildren().addAll(heading, hint, UiUtil.fieldLabel("Task chat"), chat, messageComposer, progressBox, reviewBox);
        return box;
    }
}
