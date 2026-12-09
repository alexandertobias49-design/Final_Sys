package com.dssc.service;

import com.dssc.model.Classroom;
import com.dssc.model.Equipment;
import com.dssc.model.LookupItem;
import com.dssc.model.OperationResult;

import javafx.scene.image.Image;

import java.io.File;
import java.util.List;

/**
 * Admin inventory management for classrooms and equipment, including the one
 * primary image per record. Implemented by AdminCatalogServiceImpl.
 */
public interface AdminCatalogService {

    List<Classroom> getClassrooms();

    List<Equipment> getEquipment();

    List<LookupItem> getBuildings() throws Exception;

    List<LookupItem> getClassroomCategories() throws Exception;

    List<LookupItem> getEquipmentCategories() throws Exception;

    /** Available stock for display in the equipment table. */
    int getAvailableQuantity(int equipmentId);

    int getCommittedQuantity(int equipmentId);

    Image loadImage(String storedPath);

    Image getPlaceholder();

    /**
     * Creates or updates a classroom.
     * @param newImage   optional replacement image (null keeps the current one)
     * @param removeImage true to clear the stored image
     */
    OperationResult saveClassroom(Classroom classroom, File newImage, boolean removeImage);

    OperationResult deleteClassroom(int classroomId);

    OperationResult setClassroomStatus(int classroomId, String status);

    OperationResult saveEquipment(Equipment equipment, File newImage, boolean removeImage);

    OperationResult deleteEquipment(int equipmentId);

    OperationResult setEquipmentStatus(int equipmentId, String status);
}
