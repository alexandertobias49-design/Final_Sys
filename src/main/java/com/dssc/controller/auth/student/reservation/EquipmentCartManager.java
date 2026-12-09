
package com.dssc.controller.auth.student.reservation;

import com.dssc.model.Equipment;
import com.dssc.model.ReservationItem;
import com.dssc.service.EquipmentService;

import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class EquipmentCartManager {

    private final ObservableList<ReservationItem> cartItems;
    private final Map<Integer, Equipment> equipmentCache;
    private final EquipmentService equipmentService;
    private final VBox equipmentRowsContainer;

    private final Supplier<LocalDate> equipmentBorrowDateSupplier;
    private final Supplier<LocalTime> equipmentBorrowTimeSupplier;
    private final Supplier<LocalDate> returnDateSupplier;
    private final Supplier<LocalTime> returnTimeSupplier;
    private final Supplier<LocalDate> reservationDateSupplier;
    private final Supplier<LocalTime> eventEndTimeSupplier;

    private final Runnable updateSummaryCallback;
    private final Runnable resetAvailabilityCallback;
    private final Runnable updateReturnScheduleVisibilityCallback;
    private final Consumer<String> successStatusCallback;
    private final Consumer<String> errorStatusCallback;

    public EquipmentCartManager(
            ObservableList<ReservationItem> cartItems,
            Map<Integer, Equipment> equipmentCache,
            EquipmentService equipmentService,
            VBox equipmentRowsContainer,
            Supplier<LocalDate> equipmentBorrowDateSupplier,
            Supplier<LocalTime> equipmentBorrowTimeSupplier,
            Supplier<LocalDate> returnDateSupplier,
            Supplier<LocalTime> returnTimeSupplier,
            Supplier<LocalDate> reservationDateSupplier,
            Supplier<LocalTime> eventEndTimeSupplier,
            Runnable updateSummaryCallback,
            Runnable resetAvailabilityCallback,
            Runnable updateReturnScheduleVisibilityCallback,
            Consumer<String> successStatusCallback,
            Consumer<String> errorStatusCallback
    ) {
        this.cartItems = cartItems;
        this.equipmentCache = equipmentCache;
        this.equipmentService = equipmentService;
        this.equipmentRowsContainer = equipmentRowsContainer;

        this.equipmentBorrowDateSupplier = equipmentBorrowDateSupplier;
        this.equipmentBorrowTimeSupplier = equipmentBorrowTimeSupplier;
        this.returnDateSupplier = returnDateSupplier;
        this.returnTimeSupplier = returnTimeSupplier;
        this.reservationDateSupplier = reservationDateSupplier;
        this.eventEndTimeSupplier = eventEndTimeSupplier;

        this.updateSummaryCallback = updateSummaryCallback;
        this.resetAvailabilityCallback = resetAvailabilityCallback;
        this.updateReturnScheduleVisibilityCallback =
                updateReturnScheduleVisibilityCallback;

        this.successStatusCallback = successStatusCallback;
        this.errorStatusCallback = errorStatusCallback;
    }

    public boolean addEquipmentToCart(Equipment equipment) {

        if (equipment == null) {
            return false;
        }

        Equipment selectedEquipment =
                equipmentCache.get(equipment.getEquipmentId());

        if (selectedEquipment == null) {

            selectedEquipment = equipmentService.findById(
                    equipment.getEquipmentId()
            );

            if (selectedEquipment == null) {
                showError(
                        "Equipment could not be found in the database."
                );
                return false;
            }

            equipmentCache.put(
                    selectedEquipment.getEquipmentId(),
                    selectedEquipment
            );
        }

        int availableQuantity =
                getAvailableQuantityForCurrentForm(selectedEquipment);

        for (ReservationItem item : cartItems) {

            if (item.getEquipmentId()
                    == selectedEquipment.getEquipmentId()) {

                if (item.getQuantity() >= availableQuantity) {
                    showError(
                            "Only " + availableQuantity
                                    + " unit(s) available for "
                                    + selectedEquipment.getEquipmentName()
                                    + " during the selected period."
                    );
                    return false;
                }

                item.setQuantity(item.getQuantity() + 1);

                refreshCartAfterEquipmentChange();

                showSuccess(
                        "Added " + selectedEquipment.getEquipmentName()
                );

                return true;
            }
        }

        if (availableQuantity <= 0) {
            showError(
                    selectedEquipment.getEquipmentName()
                            + " is unavailable for the selected period."
            );
            return false;
        }

        ReservationItem newItem = new ReservationItem(
                selectedEquipment.getEquipmentId(),
                1
        );

        newItem.setEquipmentName(
                selectedEquipment.getEquipmentName()
        );

        newItem.setEquipmentCode(
                selectedEquipment.getEquipmentCode()
        );

        cartItems.add(newItem);

        refreshCartAfterEquipmentChange();

        showSuccess(
                "Added " + selectedEquipment.getEquipmentName()
        );

        return true;
    }

    public int getAvailableQuantityForCurrentForm(
            Equipment equipment
    ) {

        if (equipment == null) {
            return 0;
        }

        LocalDate borrowDate =
                equipmentBorrowDateSupplier.get();

        LocalTime borrowTime =
                equipmentBorrowTimeSupplier.get();

        LocalDate selectedReturnDate =
                returnDateSupplier.get();

        LocalTime selectedReturnTime =
                returnTimeSupplier.get();

        LocalDate eventDate =
                reservationDateSupplier.get();

        LocalTime eventEnd =
                eventEndTimeSupplier.get();

        if (borrowDate != null
                && borrowTime != null
                && selectedReturnDate != null
                && selectedReturnTime != null) {

            return equipmentService.getAvailableQuantity(
                    equipment.getEquipmentId(),
                    borrowDate,
                    borrowTime,
                    selectedReturnDate,
                    selectedReturnTime
            );
        }

        /*
         * When the borrowing schedule is selected but the return
         * schedule is incomplete, use the event end as a temporary
         * availability estimate.
         */
        if (borrowDate != null
                && borrowTime != null
                && eventDate != null
                && eventEnd != null) {

            LocalDateTime borrowStart = LocalDateTime.of(
                    borrowDate,
                    borrowTime
            );

            LocalDateTime eventEndDateTime = LocalDateTime.of(
                    eventDate,
                    eventEnd
            );

            if (borrowStart.isBefore(eventEndDateTime)) {

                return equipmentService.getAvailableQuantity(
                        equipment.getEquipmentId(),
                        borrowDate,
                        borrowTime,
                        eventDate,
                        eventEnd
                );
            }
        }

        /*
         * Equipment can be added before schedules are selected.
         * Final validation still requires the applicable schedules.
         */
        return equipment.getTotalQuantity();
    }

    public void rebuildEquipmentRows() {

        if (equipmentRowsContainer == null) {
            return;
        }

        equipmentRowsContainer.getChildren().clear();

        for (ReservationItem item : cartItems) {
            equipmentRowsContainer.getChildren().add(
                    buildEquipmentRow(item)
            );
        }

        updateReturnScheduleVisibilityCallback.run();
    }

    private HBox buildEquipmentRow(ReservationItem item) {

        StackPane thumb = new StackPane();
        thumb.getStyleClass().add("equipment-thumb");
        thumb.setMinSize(52, 52);
        thumb.setPrefSize(52, 52);
        thumb.setMaxSize(52, 52);

        Label nameLabel = new Label(item.getEquipmentName());
        nameLabel.getStyleClass().add("equipment-row-name");

        Equipment equipment =
                equipmentCache.get(item.getEquipmentId());

        int totalStock = equipment != null
                ? equipment.getTotalQuantity()
                : 0;

        Label availableLabel = new Label(
                "Total stock: " + totalStock
        );

        availableLabel.getStyleClass().add(
                "equipment-row-available"
        );

        VBox infoBox = new VBox(2, nameLabel, availableLabel);
        infoBox.setAlignment(Pos.CENTER_LEFT);

        HBox.setHgrow(infoBox, Priority.ALWAYS);

        Button minus = new Button("−");
        minus.getStyleClass().add("qty-button");
        minus.setOnAction(event -> changeQuantity(item, -1));

        Label quantityLabel =
                new Label(String.valueOf(item.getQuantity()));

        quantityLabel.getStyleClass().add("qty-value");

        Button plus = new Button("+");
        plus.getStyleClass().add("qty-button");
        plus.setOnAction(event -> changeQuantity(item, 1));

        Button remove = new Button("×");
        remove.getStyleClass().add("remove-button");
        remove.setOnAction(event -> removeItem(item));

        HBox row = new HBox(
                16,
                thumb,
                infoBox,
                minus,
                quantityLabel,
                plus,
                remove
        );

        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("equipment-row");

        return row;
    }

    private void changeQuantity(
            ReservationItem item,
            int delta
    ) {

        int newQuantity = item.getQuantity() + delta;

        if (newQuantity < 1) {
            return;
        }

        if (delta > 0) {

            Equipment equipment =
                    equipmentCache.get(item.getEquipmentId());

            if (equipment == null) {
                showError(
                        "Equipment information could not be loaded."
                );
                return;
            }

            int available =
                    getAvailableQuantityForCurrentForm(equipment);

            if (newQuantity > available) {
                showError(
                        "Only " + available
                                + " unit(s) are available for the selected period."
                );
                return;
            }
        }

        item.setQuantity(newQuantity);

        refreshCartAfterEquipmentChange();
    }

    private void removeItem(ReservationItem item) {

        if (item == null) {
            return;
        }

        cartItems.remove(item);

        rebuildEquipmentRows();
        updateSummaryCallback.run();
        resetAvailabilityCallback.run();

        showSuccess(
                "Removed " + item.getEquipmentName()
        );
    }

    private void refreshCartAfterEquipmentChange() {

        rebuildEquipmentRows();
        updateSummaryCallback.run();
        resetAvailabilityCallback.run();
    }

    private void showSuccess(String message) {
        if (successStatusCallback != null) {
            successStatusCallback.accept(message);
        }
    }

    private void showError(String message) {
        if (errorStatusCallback != null) {
            errorStatusCallback.accept(message);
        }
    }
}
