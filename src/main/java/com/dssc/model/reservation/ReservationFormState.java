
package com.dssc.model.reservation;

import com.dssc.model.Classroom;
import com.dssc.model.ReservationItem;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ReservationFormState {

    private final Classroom classroom;

    private final LocalDate date;
    private final LocalTime start;
    private final LocalTime end;

    private final LocalDate equipmentBorrowDate;
    private final LocalTime equipmentBorrowTime;

    private final LocalDate returnDate;
    private final LocalTime returnTime;

    private final String purpose;

    private final List<ReservationItem> items;

    public ReservationFormState(
            Classroom classroom,
            LocalDate date,
            LocalTime start,
            LocalTime end,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            String purpose,
            List<ReservationItem> items
    ) {
        this.classroom = classroom;

        this.date = date;
        this.start = start;
        this.end = end;

        this.equipmentBorrowDate = equipmentBorrowDate;
        this.equipmentBorrowTime = equipmentBorrowTime;

        this.returnDate = returnDate;
        this.returnTime = returnTime;

        this.purpose = purpose;

        this.items = new ArrayList<>();

        if (items != null) {
            for (ReservationItem item : items) {

                if (item == null) {
                    continue;
                }

                ReservationItem copy = new ReservationItem(
                        item.getEquipmentId(),
                        item.getQuantity()
                );

                copy.setEquipmentName(item.getEquipmentName());
                copy.setEquipmentCode(item.getEquipmentCode());

                this.items.add(copy);
            }
        }
    }

    public Classroom getClassroom() {
        return classroom;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    public LocalDate getEquipmentBorrowDate() {
        return equipmentBorrowDate;
    }

    public LocalTime getEquipmentBorrowTime() {
        return equipmentBorrowTime;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public LocalTime getReturnTime() {
        return returnTime;
    }

    public String getPurpose() {
        return purpose;
    }

    public List<ReservationItem> getItems() {
        return new ArrayList<>(items);
    }
}
