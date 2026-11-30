package com.thapar.tasks.ui;

import com.thapar.tasks.dao.TaskDAO;
import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.model.Task;
import com.thapar.tasks.util.Session;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Browse open tasks: search, filter by category, sort, "matches my skills". */
public class BrowsePane {

    private static final String ALL = "All categories";
    private static final String SORT_NEWEST = "Newest first";
    private static final String SORT_DEADLINE = "Deadline (soonest)";
    private static final String SORT_TITLE = "Title (A-Z)";

    private final MainView main;
    private final TaskDAO taskDAO = new TaskDAO();

    private final TableView<Task> table = new TableView<>();
    private final TextField search = new TextField();
    private final ComboBox<String> category = new ComboBox<>();
    private final ComboBox<String> sort = new ComboBox<>();
    private final CheckBox hideExpired = new CheckBox("Hide expired");
    private final CheckBox skillMatch = new CheckBox("Matches my skills");
    private final Label stats = new Label();

    private List<Task> allOpen = new ArrayList<>();

    public BrowsePane(MainView main) {
        this.main = main;
    }

    public Parent getView() {
        search.setPromptText("Search title or description...");
        search.setPrefWidth(220);
        search.setMinWidth(140);
        HBox.setHgrow(search, Priority.ALWAYS);
        category.setPrefWidth(170);
        sort.setPrefWidth(165);
        hideExpired.setMinWidth(Region.USE_PREF_SIZE);
        skillMatch.setMinWidth(Region.USE_PREF_SIZE);

        category.getItems().add(ALL);
        category.getItems().addAll(Task.CATEGORIES);
        category.setValue(ALL);

        sort.getItems().addAll(SORT_NEWEST, SORT_DEADLINE, SORT_TITLE);
        sort.setValue(SORT_NEWEST);

        hideExpired.setSelected(true);
        if (Session.getUser().getSkillSet().isEmpty()) {
            skillMatch.setDisable(true);   // nothing to match against
        }

        // Event listeners: re-filter whenever any control changes
        search.textProperty().addListener((obs, oldText, newText) -> applyFilters());
        category.setOnAction(e -> applyFilters());
        sort.setOnAction(e -> applyFilters());
        hideExpired.setOnAction(e -> applyFilters());
        skillMatch.setOnAction(e -> applyFilters());

        HBox filters = new HBox(10, search, category, sort, hideExpired, skillMatch);
        filters.getStyleClass().add("toolbar");

        buildTable();

        Button view = new Button("View / apply");
        view.getStyleClass().add("primary");
        view.setOnAction(e -> openSelected());
        Button refresh = new Button("Refresh");
        refresh.setOnAction(e -> load());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        stats.getStyleClass().add("muted");
        refresh.setMinWidth(Region.USE_PREF_SIZE);
        view.setMinWidth(Region.USE_PREF_SIZE);
        stats.setMinWidth(0);
        HBox bottom = new HBox(10, stats, spacer, refresh, view);

        VBox page = new VBox(14,
            UiUtil.pageTitle("Open tasks"),
            UiUtil.muted("Double-click a task to see details and apply."),
            filters, table, bottom);
        page.getStyleClass().add("content");
        VBox.setVgrow(table, Priority.ALWAYS);

        load();
        return page;
    }

    private void buildTable() {
        table.getColumns().add(UiUtil.<Task, String>column("Title", "title", 300));
        table.getColumns().add(UiUtil.<Task, String>column("Category", "category", 140));
        table.getColumns().add(UiUtil.<Task, String>column("Pay", "pay", 100));
        table.getColumns().add(UiUtil.<Task, LocalDate>column("Deadline", "deadline", 105));
        table.getColumns().add(UiUtil.<Task, String>column("Time left", "daysLeftText", 85));
        table.getColumns().add(UiUtil.<Task, String>column("Posted by", "posterName", 130));
        table.getColumns().add(UiUtil.<Task, Integer>column("Applicants", "applicantCount", 85));
        table.setPlaceholder(UiUtil.muted("No tasks match. Try clearing the filters."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                openSelected();
            }
        });
    }

    private void load() {
        try {
            allOpen = taskDAO.findOpen();
        } catch (DataAccessException ex) {
            Alerts.error("Database error", ex.getMessage());
            allOpen = new ArrayList<>();
        }
        applyFilters();
    }

    /** Filters with an Iterator, then sorts with a Comparator. */
    private void applyFilters() {
        List<Task> result = new ArrayList<>(allOpen);
        String text = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        String cat = category.getValue();
        Set<String> mySkills = Session.getUser().getSkillSet();

        Iterator<Task> it = result.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            boolean keep = true;
            if (!ALL.equals(cat) && !t.getCategory().equals(cat)) keep = false;
            if (hideExpired.isSelected() && t.isExpired()) keep = false;
            if (skillMatch.isSelected() && !t.matchesSkills(mySkills)) keep = false;
            if (!text.isEmpty()
                    && !t.getTitle().toLowerCase().contains(text)
                    && !t.getDescription().toLowerCase().contains(text)) keep = false;
            if (!keep) {
                it.remove();
            }
        }

        result.sort(chosenComparator());
        table.getItems().setAll(result);
        updateStats(result);
    }

    private Comparator<Task> chosenComparator() {
        String choice = sort.getValue();
        if (SORT_DEADLINE.equals(choice)) {
            return Comparator.comparing(Task::getDeadline);
        }
        if (SORT_TITLE.equals(choice)) {
            return Comparator.comparing(Task::getTitle, String.CASE_INSENSITIVE_ORDER);
        }
        return Comparator.comparing(Task::getCreatedAt).thenComparing(Task::getId).reversed();
    }

    /** Counts tasks per category with a HashMap, e.g. "Coding 2 · Design 1". */
    private void updateStats(List<Task> shown) {
        Map<String, Integer> counts = new HashMap<>();
        for (Task t : shown) {
            counts.put(t.getCategory(), counts.getOrDefault(t.getCategory(), 0) + 1);
        }
        StringBuilder sb = new StringBuilder("Showing " + shown.size() + " of " + allOpen.size());
        for (String c : Task.CATEGORIES) {
            if (counts.containsKey(c)) {
                sb.append("   ·   ").append(c).append(" ").append(counts.get(c));
            }
        }
        stats.setText(sb.toString());
    }

    private void openSelected() {
        Task t = table.getSelectionModel().getSelectedItem();
        if (t == null) {
            Alerts.warn("Select a task first.");
            return;
        }
        main.openTask(t);
        load();   // applicant counts / status may have changed
    }
}
