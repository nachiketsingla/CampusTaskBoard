package com.thapar.tasks.ui;

import com.thapar.tasks.MainApp;
import com.thapar.tasks.dao.TaskDAO;
import com.thapar.tasks.dao.NotificationDAO;
import com.thapar.tasks.dao.CollaborationDAO;
import com.thapar.tasks.model.Task;
import com.thapar.tasks.util.AppLogger;
import com.thapar.tasks.util.Config;
import com.thapar.tasks.util.Session;
import com.thapar.tasks.util.SessionStore;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The screen after login.
 * BorderPane: top = header bar, left = navigation, center = the current page.
 */
public class MainView {

    private final BorderPane root = new BorderPane();
    private final List<Button> navButtons = new ArrayList<>();
    private final ListView<Task> recentList = new ListView<>();
    private final TaskDAO taskDAO = new TaskDAO();

    private Button browseBtn, postBtn, myTasksBtn, myAppsBtn, notificationsBtn, messagesBtn;

    public Parent getView() {
        root.setTop(buildTopBar());
        root.setLeft(buildSideNav());
        showBrowse();
        return root;
    }

    private HBox buildTopBar() {
        Label brand = new Label("✦  " + Config.get("app.title"));
        brand.getStyleClass().add("brand");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label hello = new Label("●  " + Session.getUser().getName());
        hello.getStyleClass().add("muted");

        Button logout = new Button("Log out");
        logout.setOnAction(e -> {
            AppLogger.get().info("Logout: " + Session.getUser().getEmail());
            Session.logout();
            SessionStore.clear();
            MainApp.showLogin();
        });

        Button theme = new Button(MainApp.isDarkMode() ? "☀ Light" : "◐ Dark");
        theme.setOnAction(e -> { MainApp.toggleTheme(); theme.setText(MainApp.isDarkMode() ? "☀ Light" : "◐ Dark"); });
        HBox bar = new HBox(14, brand, spacer, hello, theme, logout);
        bar.getStyleClass().add("top-bar");
        return bar;
    }

    private VBox buildSideNav() {
        browseBtn = navButton("⌕   Browse tasks");
        postBtn = navButton("＋  Post a task");
        myTasksBtn = navButton("◫   My tasks");
        myAppsBtn = navButton("◌   My applications");
        notificationsBtn = navButton("●   Notifications");
        messagesBtn = navButton("✉   Messages");

        browseBtn.setOnAction(e -> showBrowse());
        postBtn.setOnAction(e -> showPostTask());
        myTasksBtn.setOnAction(e -> showMyTasks());
        myAppsBtn.setOnAction(e -> showMyApplications());
        notificationsBtn.setOnAction(e -> showNotifications());
        messagesBtn.setOnAction(e -> showMessages());

        recentList.setPlaceholder(UiUtil.muted("Tasks you open show up here"));
        recentList.setPrefHeight(190);
        // Cells that cut long titles with "..." instead of showing a sideways scrollbar
        recentList.setCellFactory(list -> new ListCell<Task>() {
            @Override
            protected void updateItem(Task item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getTitle());
                setPrefWidth(0);
            }
        });
        recentList.setOnMouseClicked(e -> {
            Task t = recentList.getSelectionModel().getSelectedItem();
            if (e.getClickCount() == 2 && t != null) {
                openTask(t);
            }
        });

        Label recentLabel = UiUtil.fieldLabel("Recently viewed");
        VBox nav = new VBox(6, browseBtn, postBtn, myTasksBtn, myAppsBtn, notificationsBtn, messagesBtn,
                            new Separator(), recentLabel, recentList);
        nav.getStyleClass().add("side-nav");
        return nav;
    }

    private Button navButton(String text) {
        Button b = new Button(text);
        b.getStyleClass().add("nav-button");
        b.setMaxWidth(Double.MAX_VALUE);
        navButtons.add(b);
        return b;
    }

    private void setActive(Button active) {
        for (Button b : navButtons) {
            b.getStyleClass().remove("active");
        }
        active.getStyleClass().add("active");
    }

    public void showBrowse() {
        setActive(browseBtn);
        root.setCenter(new BrowsePane(this).getView());
    }

    public void showPostTask() {
        setActive(postBtn);
        root.setCenter(new PostTaskPane(this).getView());
    }

    public void showMyTasks() {
        setActive(myTasksBtn);
        root.setCenter(new MyTasksPane(this).getView());
    }

    public void showMyApplications() {
        setActive(myAppsBtn);
        root.setCenter(new MyApplicationsPane(this).getView());
    }

    public void showNotifications() {
        setActive(notificationsBtn);
        NotificationDAO dao = new NotificationDAO();
        ListView<String> items = new ListView<>();
        items.getItems().setAll(dao.unread(Session.getUser().getId()));
        items.setPlaceholder(UiUtil.muted("You're all caught up."));
        items.getStyleClass().add("notification-list");
        items.setOnMouseClicked(e -> {
            if (items.getSelectionModel().getSelectedItem() != null) showMessages();
        });
        Button markRead = new Button("Mark all read");
        markRead.getStyleClass().add("primary");
        markRead.setOnAction(e -> { dao.markRead(Session.getUser().getId()); showNotifications(); });
        VBox page = new VBox(14, UiUtil.pageTitle("Notifications"),
            UiUtil.muted("Updates about applications, task status and collaborations."), items, markRead);
        page.getStyleClass().add("content");
        VBox.setVgrow(items, Priority.ALWAYS);
        root.setCenter(page);
    }

    /** A direct inbox for accepted task collaborations—no task dialog required. */
    public void showMessages() {
        setActive(messagesBtn);
        CollaborationDAO collaborationDAO = new CollaborationDAO();
        ListView<Task> conversations = new ListView<>();
        conversations.getItems().setAll(taskDAO.findCollaborationsForUser(Session.getUser().getId()));
        conversations.setPlaceholder(UiUtil.muted("Accepted tasks will appear here."));
        conversations.setPrefWidth(245);
        conversations.getStyleClass().add("conversation-list");

        Label selectedTitle = UiUtil.pageTitle("Choose a conversation");
        ListView<String> thread = new ListView<>();
        thread.getStyleClass().add("message-thread");
        thread.setPlaceholder(UiUtil.muted("Select a task from the inbox to view messages."));
        TextField draft = new TextField();
        draft.getStyleClass().add("message-input");
        draft.setPromptText("Select a conversation first");
        draft.setDisable(true);
        Button send = new Button("Send");
        send.getStyleClass().add("primary");
        send.getStyleClass().add("send-button");
        send.setDisable(true);
        Button refresh = new Button("Refresh");

        conversations.getSelectionModel().selectedItemProperty().addListener((obs, previous, task) -> {
            if (task == null) return;
            selectedTitle.setText(task.getTitle());
            thread.getItems().setAll(collaborationDAO.messages(task.getId()));
            draft.setDisable(false);
            draft.setPromptText("Write a message…");
            send.setDisable(false);
            send.setOnAction(event -> {
                String text = draft.getText() == null ? "" : draft.getText().trim();
                if (text.isEmpty()) return;
                collaborationDAO.message(task.getId(), Session.getUser().getId(), text);
                draft.clear();
                thread.getItems().setAll(collaborationDAO.messages(task.getId()));
            });
        });
        refresh.setOnAction(e -> {
            Task selected = conversations.getSelectionModel().getSelectedItem();
            conversations.getItems().setAll(taskDAO.findCollaborationsForUser(Session.getUser().getId()));
            if (selected != null) {
                conversations.getSelectionModel().select(selected);
                thread.getItems().setAll(collaborationDAO.messages(selected.getId()));
            }
        });

        HBox composer = new HBox(10, draft, send);
        composer.getStyleClass().add("message-composer");
        HBox.setHgrow(draft, Priority.ALWAYS);
        VBox inbox = new VBox(10, UiUtil.fieldLabel("Conversations"), conversations, refresh);
        inbox.getStyleClass().add("inbox-panel");
        VBox.setVgrow(conversations, Priority.ALWAYS);
        VBox conversation = new VBox(12, selectedTitle, UiUtil.muted("Private messages for this accepted task."), thread, composer);
        conversation.getStyleClass().add("chat-panel");
        VBox.setVgrow(thread, Priority.ALWAYS);
        HBox pageLayout = new HBox(18, inbox, conversation);
        pageLayout.getStyleClass().add("messages-layout");
        HBox.setHgrow(conversation, Priority.ALWAYS);
        VBox page = new VBox(14, UiUtil.pageTitle("Messages"),
            UiUtil.muted("Chat directly with your task collaborator."), pageLayout);
        page.getStyleClass().add("content");
        VBox.setVgrow(pageLayout, Priority.ALWAYS);
        root.setCenter(page);
    }

    /**
     * Opens the task detail window (waits until it is closed).
     * Loads the task fresh from the DB in case it changed.
     */
    public void openTask(Task task) {
        Optional<Task> fresh = taskDAO.findById(task.getId());
        if (fresh.isEmpty()) {
            Alerts.info("Not found", "This task has been deleted.");
            Session.removeRecent(task.getId());
            refreshRecent();
            return;
        }
        Session.addRecent(fresh.get());
        refreshRecent();
        new TaskDetailDialog(fresh.get()).showAndWait();
    }

    private void refreshRecent() {
        recentList.getItems().setAll(Session.getRecent());
    }
}
