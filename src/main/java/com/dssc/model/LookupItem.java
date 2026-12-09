package com.dssc.model;

/**
 * Small id/name pair used to fill admin combo boxes with lookup-table values
 * (building, classroomcategory, equipmentcategory, role).
 */
public class LookupItem {

    private final int id;
    private final String name;

    public LookupItem(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
