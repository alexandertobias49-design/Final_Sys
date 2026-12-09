package com.dssc.util;

import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

/**
 * Keeps a table's columns in the order its FXML declares them.
 *
 * JavaFX lets the user drag a column header somewhere else, which leaves the
 * fixed widths (image, ID, actions, ...) pointing at the wrong data. Every
 * table in the app therefore switches reordering off for all of its columns.
 * Sorting and resizing still work.
 */
public final class FixedTableColumns {

    private FixedTableColumns() {
    }

    /** Locks the given tables, including columns nested inside column groups. */
    public static void lock(TableView<?>... tables) {

        if (tables == null) {
            return;
        }

        for (TableView<?> table : tables) {
            if (table != null) {
                for (TableColumn<?, ?> column : table.getColumns()) {
                    lockColumn(column);
                }
            }
        }
    }

    private static void lockColumn(TableColumn<?, ?> column) {

        column.setReorderable(false);

        for (TableColumn<?, ?> nested : column.getColumns()) {
            lockColumn(nested);
        }
    }
}
