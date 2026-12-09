
package com.dssc.model;

public class Equipment {

    private int equipmentId;
    private String equipmentCode;
    private String equipmentName;

    private int categoryId;
    private String categoryName;

    private String description;
    private String imagePath;
    private int totalQuantity;
    private String equipmentStatus;

    public Equipment() {
    }

    // Constructor for creating a new equipment record
    public Equipment(String equipmentCode, String equipmentName,
                     int categoryId, String description,
                     String imagePath, int totalQuantity,
                     String status) {

        this.equipmentCode = equipmentCode;
        this.equipmentName = equipmentName;
        this.categoryId = categoryId;
        this.description = description;
        this.imagePath = imagePath;
        this.totalQuantity = totalQuantity;
        this.equipmentStatus = status;
    }

    // Constructor for retrieving equipment records
    public Equipment(int equipmentId, String equipmentCode,
                     String equipmentName, int categoryId,
                     String categoryName, String description,
                     String imagePath, int totalQuantity,
                     String status) {

        this.equipmentId = equipmentId;
        this.equipmentCode = equipmentCode;
        this.equipmentName = equipmentName;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.description = description;
        this.imagePath = imagePath;
        this.totalQuantity = totalQuantity;
        this.equipmentStatus = status;
    }

    public int getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(int equipmentId) {
        this.equipmentId = equipmentId;
    }

    public String getEquipmentCode() {
        return equipmentCode;
    }

    public void setEquipmentCode(String equipmentCode) {
        this.equipmentCode = equipmentCode;
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName = equipmentName;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public int getTotalQuantity() {
        return totalQuantity;
    }

    public void setTotalQuantity(int totalQuantity) {
        this.totalQuantity = totalQuantity;
    }

    public String getEquipmentStatus() {
        return equipmentStatus;
    }

    public void setEquipmentStatus(String status) {
        this.equipmentStatus = status;
    }
}
