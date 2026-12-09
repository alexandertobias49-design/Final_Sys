
package com.dssc.model;

public class ReservationItem {

    private int reservationItemId;
    private int reservationId;
    private int equipmentId;

    private String equipmentName;
    private String equipmentCode;

    private int quantity;

    public ReservationItem() {
    }

    // Constructor for adding equipment to a reservation
    public ReservationItem(int equipmentId, int quantity) {
        this.equipmentId = equipmentId;
        this.quantity = quantity;
    }

    // Constructor for retrieving reservation item records
    public ReservationItem(int reservationItemId,
                           int reservationId,
                           int equipmentId,
                           String equipmentName,
                           String equipmentCode,
                           int quantity) {

        this.reservationItemId = reservationItemId;
        this.reservationId = reservationId;
        this.equipmentId = equipmentId;
        this.equipmentName = equipmentName;
        this.equipmentCode = equipmentCode;
        this.quantity = quantity;
    }

    public int getReservationItemId() {
        return reservationItemId;
    }

    public void setReservationItemId(int reservationItemId) {
        this.reservationItemId = reservationItemId;
    }

    public int getReservationId() {
        return reservationId;
    }

    public void setReservationId(int reservationId) {
        this.reservationId = reservationId;
    }

    public int getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(int equipmentId) {
        this.equipmentId = equipmentId;
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName = equipmentName;
    }

    public String getEquipmentCode() {
        return equipmentCode;
    }

    public void setEquipmentCode(String equipmentCode) {
        this.equipmentCode = equipmentCode;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
