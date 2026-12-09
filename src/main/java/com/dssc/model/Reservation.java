
package com.dssc.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

public class Reservation {

    private int reservationId;
    private String reservationCode;

    private int userId;
    private String userName;
    // Display-only fields loaded from the v_reservation_overview read model.
    private String userRole;
    private String userSchoolId;

    // Discriminator of the stored workflow: "Classroom" or "Equipment".
    private String reservationType;

    private Integer classroomId;
    private String classroomName;

    // Actual event schedule.
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;

    // Separate equipment borrowing schedule.
    // These fields are NULL for classroom-only reservations.
    private LocalDate equipmentBorrowDate;
    private LocalTime equipmentBorrowTime;

    // Equipment return schedule.
    // These fields are NULL for classroom-only reservations.
    private LocalDate returnDate;
    private LocalTime returnTime;

    private String purpose;

    private String reservationStatus;
    private String adminRemarks;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Integer reviewedBy;
    private String reviewerName;
    private LocalDateTime reviewedAt;

    public Reservation() {
    }

    // Constructor for creating a new reservation.
    public Reservation(
            String reservationCode,
            int userId,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) {
        this.reservationCode = reservationCode;
        this.userId = userId;
        this.classroomId = classroomId;
        this.reservationDate = reservationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reservationStatus = "Pending";
    }

    // Constructor for retrieving reservation records.
    public Reservation(
            int reservationId,
            String reservationCode,
            int userId,
            String userName,
            Integer classroomId,
            String classroomName,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            String status,
            String adminRemarks,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            Integer reviewedBy,
            String reviewerName,
            LocalDateTime reviewedAt
    ) {
        this.reservationId = reservationId;
        this.reservationCode = reservationCode;
        this.userId = userId;
        this.userName = userName;
        this.classroomId = classroomId;
        this.classroomName = classroomName;
        this.reservationDate = reservationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reservationStatus = status;
        this.adminRemarks = adminRemarks;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.reviewedBy = reviewedBy;
        this.reviewerName = reviewerName;
        this.reviewedAt = reviewedAt;
    }

    public int getReservationId() {
        return reservationId;
    }

    public void setReservationId(int reservationId) {
        this.reservationId = reservationId;
    }

    public String getReservationCode() {
        return reservationCode;
    }

    public void setReservationCode(String reservationCode) {
        this.reservationCode = reservationCode;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    // "Classroom" or "Equipment" as stored in reservation.reservation_type.
    public String getReservationType() {
        return reservationType;
    }

    public void setReservationType(String reservationType) {
        this.reservationType = reservationType;
    }

    public boolean isClassroomReservation() {
        if (reservationType != null) {
            return "Classroom".equalsIgnoreCase(reservationType);
        }
        return classroomId != null;
    }

    public boolean isEquipmentReservation() {
        if (reservationType != null) {
            return "Equipment".equalsIgnoreCase(reservationType);
        }
        return equipmentBorrowDate != null;
    }

    public String getUserRole() {
        return userRole;
    }

    public void setUserRole(String userRole) {
        this.userRole = userRole;
    }

    public String getUserSchoolId() {
        return userSchoolId;
    }

    public void setUserSchoolId(String userSchoolId) {
        this.userSchoolId = userSchoolId;
    }

    public Integer getClassroomId() {
        return classroomId;
    }

    public void setClassroomId(Integer classroomId) {
        this.classroomId = classroomId;
    }

    public String getClassroomName() {
        return classroomName;
    }

    public void setClassroomName(String classroomName) {
        this.classroomName = classroomName;
    }

    // Event reservation date.
    public LocalDate getReservationDate() {
        return reservationDate;
    }

    public void setReservationDate(LocalDate reservationDate) {
        this.reservationDate = reservationDate;
    }

    // Event start time.
    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    // Event end time.
    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    // Equipment borrow date.
    public LocalDate getEquipmentBorrowDate() {
        return equipmentBorrowDate;
    }

    public void setEquipmentBorrowDate(LocalDate equipmentBorrowDate) {
        this.equipmentBorrowDate = equipmentBorrowDate;
    }

    // Equipment borrow time.
    public LocalTime getEquipmentBorrowTime() {
        return equipmentBorrowTime;
    }

    public void setEquipmentBorrowTime(LocalTime equipmentBorrowTime) {
        this.equipmentBorrowTime = equipmentBorrowTime;
    }

    // Equipment return date.
    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    // Equipment return time.
    public LocalTime getReturnTime() {
        return returnTime;
    }

    public void setReturnTime(LocalTime returnTime) {
        this.returnTime = returnTime;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public String getReservationStatus() {
        return reservationStatus;
    }

    public void setReservationStatus(String status) {
        this.reservationStatus = status;
    }

    public String getAdminRemarks() {
        return adminRemarks;
    }

    public void setAdminRemarks(String adminRemarks) {
        this.adminRemarks = adminRemarks;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(Integer reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
}
