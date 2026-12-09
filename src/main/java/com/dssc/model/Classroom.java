
package com.dssc.model;

public class Classroom {

    private int classroomId;
    private String classroomCode;
    private String classroomName;

    private int categoryId;
    private String categoryName;

    private int buildingId;
    private String buildingName;

    private int capacity;
    private String description;
    private String imagePath;
    private String classroomStatus;

    public Classroom() {
    }

    // Constructor for creating a new classroom
    public Classroom(String classroomCode, String classroomName,
                     int categoryId, int buildingId, int capacity,
                     String description, String imagePath, String status) {

        this.classroomCode = classroomCode;
        this.classroomName = classroomName;
        this.categoryId = categoryId;
        this.buildingId = buildingId;
        this.capacity = capacity;
        this.description = description;
        this.imagePath = imagePath;
        this.classroomStatus = status;
    }

    // Constructor for retrieving classroom records
    public Classroom(int classroomId, String classroomCode,
                     String classroomName, int categoryId,
                     String categoryName, int buildingId,
                     String buildingName, int capacity,
                     String description, String imagePath,
                     String status) {

        this.classroomId = classroomId;
        this.classroomCode = classroomCode;
        this.classroomName = classroomName;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.buildingId = buildingId;
        this.buildingName = buildingName;
        this.capacity = capacity;
        this.description = description;
        this.imagePath = imagePath;
        this.classroomStatus = status;
    }

    public int getClassroomId() {
        return classroomId;
    }

    public void setClassroomId(int classroomId) {
        this.classroomId = classroomId;
    }

    public String getClassroomCode() {
        return classroomCode;
    }

    public void setClassroomCode(String classroomCode) {
        this.classroomCode = classroomCode;
    }

    public String getClassroomName() {
        return classroomName;
    }

    public void setClassroomName(String classroomName) {
        this.classroomName = classroomName;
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

    public int getBuildingId() {
        return buildingId;
    }

    public void setBuildingId(int buildingId) {
        this.buildingId = buildingId;
    }

    public String getBuildingName() {
        return buildingName;
    }

    public void setBuildingName(String buildingName) {
        this.buildingName = buildingName;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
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

    public String getClassroomStatus() {
        return classroomStatus;
    }

    public void setClassroomStatus(String status) {
        this.classroomStatus = status;
    }
}
