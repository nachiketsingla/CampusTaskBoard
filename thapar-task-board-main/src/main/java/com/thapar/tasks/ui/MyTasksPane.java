package com.thapar.tasks.ui;

import com.thapar.tasks.MainApp;
import com.thapar.tasks.dao.TaskDAO;
import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.model.Task;
import com.thapar.tasks.util.AppLogger;
import com.thapar.tasks.util.CsvExporter;
import com.thapar.tasks.util.Session;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Tasks I posted: manage applicants, complete, delete, export to CSV. */
public class MyTasksPane {

    private final MainView main;
    private final TaskDAO taskDAO = new TaskDAO();
    private final TableView<Task> table = new TableView<>();

    public MyTasksPane(MainView main) {
        this.main = main;
    }

    public Parent getView() {
        table.getColumns().add(UiUtil.<Task, String>column("Title", "title", 300));
        table.getColumns().add(UiUtil.<Task, String>column("Category", "category", 140));
        table.getColumns().add(UiUtil.<Task>statusColumn("Status", "status"));
        table.getColumns().add(UiUtil.<Task, Integer>column("Applicants", "applicantCount", 90));
        table.getColumns().add(UiUtil.<Task, String>column("Assigned to", "assignedText", 140));
        table.getColumns().add(UiUtil.<Task, LocalDate>column("Deadline", "deadline", 110));
        table.setPlaceholder(UiUtil.muted("You haven't posted anything yet."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) openSelected();
        });

        Button manage = new Button("Manage selected");
        manage.getStyleClass().add("primary");
        manage.setOnAction(e -> openSelected());

        Button export = new Button("Export to CSV");
        export.setOnAction(e -> exportCsv());

        Button post = new Button("+ Post a new task");
        post.setOnAction(e -> main.showPostTask());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(10, post, spacer, export, manage);

        VBox page = new VBox(14,
            UiUtil.pageTitle("My tasks"),
            UiUtil.muted("Open a task to see applicants, accept one, mark it completed or delete it."),
            table, actions);
        page.getStyleClass().add("content");
        VBox.setVgrow(table, Priority.ALWAYS);

        load();
        return page;
    }

    private void load() {
        try {
            table.getItems().setAll(taskDAO.findByPoster(Session.getUser().getId()));
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }

    private void openSelected() {
        Task t = table.getSelectionModel().getSelectedItem();
        if (t == null) {
            Alerts.warn("Select a task first.");
            return;
        }
        main.openTask(t);
        load();
    }

    private void exportCsv() {
        List<Task> tasks = new ArrayList<>(table.getItems());
        if (tasks.isEmpty()) {
            Alerts.warn("There is nothing to export yet.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save my tasks");
        chooser.setInitialFileName("my_tasks.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV file", "*.csv"));
        File file = chooser.showSaveDialog(MainApp.getStage());
        if (file == null) {
            return;   // user cancelled
        }
        try {
            CsvExporter.exportTasks(tasks, file);
            AppLogger.get().info("Exported " + tasks.size() + " tasks to " + file);
            Alerts.info("Exported", "Saved " + tasks.size() + " tasks to\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            Alerts.error("Export failed", ex.getMessage());
        }
    }
}
