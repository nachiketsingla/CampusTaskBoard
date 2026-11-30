package com.thapar.tasks.ui;

import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Region;

/** Shared bits of UI code. */
public final class UiUtil {

    private UiUtil() { }

    /**
     * Generic helper to make a TableView column.
     * S = row type (Task, Application), V = cell value type.
     * "property" is the getter name without "get", e.g. "title" -> getTitle().
     */
    public static <S, V> TableColumn<S, V> column(String header, String property, double width) {
        TableColumn<S, V> col = new TableColumn<>(header);
        col.setCellValueFactory(new PropertyValueFactory<>(property));
        col.setPrefWidth(width);
        return col;
    }

    public static Label pageTitle(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("page-title");
        return l;
    }

    public static Label muted(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        l.setWrapText(true);
        return l;
    }

    public static Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        l.setMinWidth(Region.USE_PREF_SIZE);   // never cut the label to "Descripti..."
        return l;
    }

    /** A column that shows its value as a coloured status badge. */
    public static <S> TableColumn<S, String> statusColumn(String header, String property) {
        TableColumn<S, String> col = column(header, property, 115);
        col.setCellFactory(c -> new TableCell<S, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : badge(item));
            }
        });
        return col;
    }

    /** Coloured pill for a status like OPEN / PENDING / ACCEPTED. */
    public static Label badge(String status) {
        Label l = new Label(status);
        l.getStyleClass().addAll("badge", "badge-" + status.toLowerCase());
        return l;
    }
}
