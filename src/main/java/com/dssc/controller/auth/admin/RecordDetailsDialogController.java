package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller for the modern record details card shared by the admin Equipment
 * and Classroom screens.
 *
 * FXML: /com.dssc/view/auth/dialog/record-details.fxml
 * Stylesheet: /com/dssc/css/dialog/record-details.css
 *
 * The caller supplies the values, so one card serves both record types: the
 * quantity cards are hidden when the record has none, and every info row is
 * built from the fields it passes in.
 */
public class RecordDetailsDialogController {

    /** One quiet label/value row, e.g. Category or Building. */
    public record Field(String label, String value) {
    }

    /** One quantity card with a coloured bar, e.g. Total Quantity. */
    public record Stat(String label, String value, String tone) {
    }

    @FXML private Label dialogTitleLabel;
    @FXML private Label headingLabel;
    @FXML private ImageView previewImage;
    @FXML private HBox statsBox;
    @FXML private VBox fieldsBox;

    /**
     * Fills the card before it is shown.
     *
     * @param dialogTitle  card title, e.g. {@code Equipment Details}
     * @param heading      name and code, e.g. {@code Laptop (EQ-002)}
     * @param image        record image, may be {@code null}
     * @param stats        quantity cards; empty hides the row
     * @param fields       short info rows shown above the status row
     * @param status       record status, may be {@code null}
     * @param description  free text, may be {@code null}
     */
    public void setDetails(String dialogTitle,
                           String heading,
                           Image image,
                           List<Stat> stats,
                           List<Field> fields,
                           String status,
                           String description) {

        if (dialogTitle != null && !dialogTitle.isBlank()) {
            dialogTitleLabel.setText(dialogTitle.trim());
        }

        if (heading != null && !heading.isBlank()) {
            headingLabel.setText(heading.trim());
        }

        if (image != null) {
            previewImage.setImage(image);
        }

        buildStats(stats);
        buildFields(fields, status, description);
    }

    // =========================================================
    // BUILDERS
    // =========================================================

    private void buildStats(List<Stat> stats) {

        statsBox.getChildren().clear();

        if (stats == null || stats.isEmpty()) {
            statsBox.setVisible(false);
            statsBox.setManaged(false);
            return;
        }

        for (Stat stat : stats) {

            String tone = stat.tone() == null ? "navy" : stat.tone();

            Region bar = new Region();
            bar.getStyleClass().addAll("record-details-stat-bar", "tone-" + tone);

            Label label = new Label(stat.label());
            label.getStyleClass().add("record-details-stat-label");

            Label value = new Label(stat.value() == null ? "-" : stat.value());
            value.getStyleClass().addAll("record-details-stat-value", "tone-" + tone);

            VBox text = new VBox(2, label, value);
            text.setAlignment(Pos.CENTER_LEFT);

            HBox card = new HBox(10, bar, text);
            card.setAlignment(Pos.CENTER_LEFT);
            card.getStyleClass().add("record-details-stat");
            card.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(card, Priority.ALWAYS);

            statsBox.getChildren().add(card);
        }
    }

    private void buildFields(List<Field> fields, String status, String description) {

        fieldsBox.getChildren().clear();

        if (fields != null) {
            for (Field field : fields) {
                fieldsBox.getChildren().add(fieldRow(field.label(), field.value()));
            }
        }

        if (status != null && !status.isBlank()) {
            fieldsBox.getChildren().add(statusRow(status.trim()));
        }

        if (description != null && !description.isBlank()) {
            fieldsBox.getChildren().add(descriptionBlock(description.trim()));
        }
    }

    private HBox fieldRow(String label, String value) {

        Label key = new Label(label);
        key.getStyleClass().add("record-details-field-label");

        Label val = new Label(value == null || value.isBlank() ? "-" : value);
        val.getStyleClass().add("record-details-field-value");
        val.setWrapText(true);
        val.setMaxWidth(380);
        val.setAlignment(Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(12, key, spacer, val);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("record-details-row");
        return row;
    }

    private HBox statusRow(String status) {

        Label key = new Label("Status");
        key.getStyleClass().add("record-details-field-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox badge = statusBadge(status);

        HBox row = new HBox(12, key, spacer, badge);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("record-details-row");
        return row;
    }

    private HBox statusBadge(String status) {

        String tone;
        if ("active".equalsIgnoreCase(status)) {
            tone = "badge-active";
        } else if ("inactive".equalsIgnoreCase(status)) {
            tone = "badge-inactive";
        } else {
            tone = "badge-neutral";
        }

        Region dot = new Region();
        dot.getStyleClass().add("record-details-badge-dot");

        Label text = new Label(status);
        text.getStyleClass().add("record-details-badge-text");

        HBox badge = new HBox(dot, text);
        badge.getStyleClass().addAll("record-details-badge", tone);
        return badge;
    }

    private VBox descriptionBlock(String description) {

        Label key = new Label("Description");
        key.getStyleClass().add("record-details-field-label");

        Label value = new Label(description);
        value.getStyleClass().add("record-details-field-value");
        value.setWrapText(true);
        value.setMaxWidth(Double.MAX_VALUE);
        value.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(4, key, value);
        box.setAlignment(Pos.TOP_LEFT);
        box.getStyleClass().add("record-details-row");
        return box;
    }

    @FXML
    private void handleClose(ActionEvent event) {
        ModalOverlay.close(event);
    }
}
