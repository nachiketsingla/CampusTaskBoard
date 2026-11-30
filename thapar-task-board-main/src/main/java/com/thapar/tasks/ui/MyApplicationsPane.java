package com.thapar.tasks.ui;

import com.thapar.tasks.dao.ApplicationDAO;
import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.model.Application;
import com.thapar.tasks.model.Task;
import com.thapar.tasks.util.Session;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Tasks I applied to, with their status. */
public class MyApplicationsPane {

    private final MainView main;
    private final ApplicationDAO appDAO = new ApplicationDAO();
    private final TableView<Application> table = new TableView<>();

    public MyApplicationsPane(MainView main) {
        this.main = main;
    }

    public Parent getView() {
        table.getColumns().add(UiUtil.<Application, String>column("Task", "taskTitle", 290));
        table.getColumns().add(UiUtil.<Application, String>column("Posted by", "posterName", 140));
        table.getColumns().add(UiUtil.<Application>statusColumn("My status", "status"));
        table.getColumns().add(UiUtil.<Application, String>column("Contact", "contactText", 170));
        table.getColumns().add(UiUtil.<Application, String>column("Applied", "appliedAtText", 140));
        table.setPlaceholder(UiUtil.muted("You haven't applied to any task yet. Go to 'Browse tasks'."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) openSelected();
        });

        Button view = new Button("View task");
        view.getStyleClass().add("primary");
        view.setOnAction(e -> openSelected());

        Button withdraw = new Button("Withdraw");
        withdraw.getStyleClass().add("danger");
        withdraw.setOnAction(e -> withdrawSelected());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(10, spacer, withdraw, view);

        VBox page = new VBox(14,
            UiUtil.pageTitle("My applications"),
            UiUtil.muted("When a poster accepts you, their email appears under Contact."),
            table, actions);
        page.getStyleClass().add("content");
        VBox.setVgrow(table, Priority.ALWAYS);

        load();
        return page;
    }

    private void load() {
        try {
            table.getItems().setAll(appDAO.findByApplicant(Session.getUser().getId()));
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }

    private Application selected() {
        Application a = table.getSelectionModel().getSelectedItem();
        if (a == null) {
            Alerts.warn("Select an application first.");
        }
        return a;
    }

    private void openSelected() {
        Application a = selected();
        if (a == null) return;
        Task t = new Task();
        t.setId(a.getTaskId());
        main.openTask(t);
        load();
    }

    private void withdrawSelected() {
        Application a = selected();
        if (a == null) return;
        if (!Application.PENDING.equals(a.getStatus())) {
            Alerts.warn("Only pending applications can be withdrawn.");
            return;
        }
        if (!Alerts.confirm("Withdraw", "Withdraw your application to \"" + a.getTaskTitle() + "\"?")) {
            return;
        }
        try {
            appDAO.withdraw(a.getId(), Session.getUser().getId());
            load();
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
        }
    }
}
