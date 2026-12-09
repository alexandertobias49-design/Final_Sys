package com.dssc.service.impl;

import com.dssc.dao.AdminDAO;
import com.dssc.dao.ClassroomDAO;
import com.dssc.dao.EquipmentDAO;
import com.dssc.model.Classroom;
import com.dssc.model.Equipment;
import com.dssc.model.LookupItem;
import com.dssc.model.OperationResult;
import com.dssc.service.AdminCatalogService;
import com.dssc.service.ImageStorageService;

import javafx.scene.image.Image;

import java.io.File;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;

/**
 * Classroom and equipment administration.
 *
 * Image rules enforced here:
 *   - one primary image per record;
 *   - the file is written to DSSCReserve/images before the database row;
 *   - the previous file is deleted only after the database update succeeded;
 *   - editing unrelated fields keeps the current image untouched.
 */
public class AdminCatalogServiceImpl implements AdminCatalogService {

    private final ClassroomDAO classroomDAO;
    private final EquipmentDAO equipmentDAO;
    private final AdminDAO adminDAO;
    private final ImageStorageService imageStorageService;

    public AdminCatalogServiceImpl(
            ClassroomDAO classroomDAO,
            EquipmentDAO equipmentDAO,
            AdminDAO adminDAO,
            ImageStorageService imageStorageService) {
        this.classroomDAO = classroomDAO;
        this.equipmentDAO = equipmentDAO;
        this.adminDAO = adminDAO;
        this.imageStorageService = imageStorageService;
    }

    @Override
    public List<Classroom> getClassrooms() {
        try {
            return classroomDAO.getAllClassrooms();
        } catch (Exception exception) {
            System.err.println("Unable to load classrooms: " + exception.getMessage());
            return List.of();
        }
    }

    @Override
    public List<Equipment> getEquipment() {
        try {
            return equipmentDAO.getAllEquipment();
        } catch (Exception exception) {
            System.err.println("Unable to load equipment: " + exception.getMessage());
            return List.of();
        }
    }

    @Override
    public List<LookupItem> getBuildings() throws Exception {
        return adminDAO.getBuildings();
    }

    @Override
    public List<LookupItem> getClassroomCategories() throws Exception {
        return adminDAO.getClassroomCategories();
    }

    @Override
    public List<LookupItem> getEquipmentCategories() throws Exception {
        return adminDAO.getEquipmentCategories();
    }

    @Override
    public int getAvailableQuantity(int equipmentId) {
        try {
            Equipment equipment = equipmentDAO.findById(equipmentId);
            if (equipment == null) {
                return 0;
            }
            return Math.max(0,
                    equipment.getTotalQuantity() - equipmentDAO.getCommittedQuantity(equipmentId));
        } catch (Exception exception) {
            return 0;
        }
    }

    @Override
    public int getCommittedQuantity(int equipmentId) {
        try {
            return equipmentDAO.getCommittedQuantity(equipmentId);
        } catch (Exception exception) {
            return 0;
        }
    }

    @Override
    public Image loadImage(String storedPath) {
        return imageStorageService.loadImage(storedPath);
    }

    @Override
    public Image getPlaceholder() {
        return imageStorageService.getPlaceholder();
    }

    // =========================================================
    // CLASSROOM
    // =========================================================

    @Override
    public OperationResult saveClassroom(
            Classroom classroom, File newImage, boolean removeImage) {

        String validation = validateClassroom(classroom);
        if (validation != null) {
            return OperationResult.failure(validation);
        }

        try {
            boolean isNew = classroom.getClassroomId() <= 0;

            Classroom duplicate = classroomDAO.findByCode(classroom.getClassroomCode().trim());
            if (duplicate != null
                    && (isNew || duplicate.getClassroomId() != classroom.getClassroomId())) {
                return OperationResult.failure("A classroom with this code already exists.");
            }

            String previousPath = classroom.getImagePath();
            String storedNewPath = null;

            if (newImage != null) {
                storedNewPath = imageStorageService.saveImage(newImage, "classrooms");
                classroom.setImagePath(storedNewPath);
            } else if (removeImage) {
                classroom.setImagePath(null);
            }

            boolean saved = isNew
                    ? classroomDAO.addClassroom(classroom)
                    : classroomDAO.updateClassroom(classroom);

            if (!saved) {
                if (storedNewPath != null) {
                    imageStorageService.deleteImage(storedNewPath);
                }
                return OperationResult.failure("Failed to save the classroom. Please try again.");
            }

            // The old file is removed only after the database commit.
            if ((storedNewPath != null || removeImage)
                    && previousPath != null && !previousPath.isBlank()) {
                imageStorageService.deleteImage(previousPath);
            }

            return OperationResult.success(isNew
                    ? "Classroom added successfully."
                    : "Classroom updated successfully.");

        } catch (ImageStorageService.ImageStorageException exception) {
            return OperationResult.failure(exception.getMessage());
        } catch (SQLIntegrityConstraintViolationException exception) {
            return OperationResult.failure("A classroom with this code already exists.");
        } catch (Exception exception) {
            System.err.println("Classroom save error: " + exception.getMessage());
            return OperationResult.failure("Failed to save the classroom. Please try again.");
        }
    }

    @Override
    public OperationResult deleteClassroom(int classroomId) {
        try {
            if (classroomDAO.isReferencedByReservation(classroomId)) {
                return OperationResult.failure(
                        "This classroom cannot be deleted because reservations reference it. "
                                + "Set its status to Inactive instead.");
            }
            Classroom existing = classroomDAO.findById(classroomId);
            if (existing == null) {
                return OperationResult.failure("The classroom could not be found.");
            }

            if (!classroomDAO.deleteClassroom(classroomId)) {
                return OperationResult.failure("Failed to delete the classroom. Please try again.");
            }

            if (existing.getImagePath() != null) {
                imageStorageService.deleteImage(existing.getImagePath());
            }
            return OperationResult.success("Classroom deleted successfully.");

        } catch (SQLIntegrityConstraintViolationException exception) {
            return OperationResult.failure(
                    "This classroom is still referenced by other records and cannot be deleted.");
        } catch (Exception exception) {
            System.err.println("Classroom delete error: " + exception.getMessage());
            return OperationResult.failure("Failed to delete the classroom. Please try again.");
        }
    }

    @Override
    public OperationResult setClassroomStatus(int classroomId, String status) {
        try {
            return classroomDAO.updateStatus(classroomId, status)
                    ? OperationResult.success("Classroom status updated.")
                    : OperationResult.failure("Failed to update the classroom status.");
        } catch (Exception exception) {
            return OperationResult.failure("Failed to update the classroom status.");
        }
    }

    private String validateClassroom(Classroom classroom) {
        if (classroom.getClassroomCode() == null || classroom.getClassroomCode().isBlank()) {
            return "Please enter a classroom code.";
        }
        if (classroom.getClassroomName() == null || classroom.getClassroomName().isBlank()) {
            return "Please enter a classroom name.";
        }
        if (classroom.getCategoryId() <= 0) {
            return "Please select a classroom category.";
        }
        if (classroom.getBuildingId() <= 0) {
            return "Please select a building.";
        }
        if (classroom.getCapacity() <= 0) {
            return "Capacity must be greater than zero.";
        }
        classroom.setClassroomCode(classroom.getClassroomCode().trim());
        classroom.setClassroomName(classroom.getClassroomName().trim());
        return null;
    }

    // =========================================================
    // EQUIPMENT
    // =========================================================

    @Override
    public OperationResult saveEquipment(
            Equipment equipment, File newImage, boolean removeImage) {

        String validation = validateEquipment(equipment);
        if (validation != null) {
            return OperationResult.failure(validation);
        }

        try {
            boolean isNew = equipment.getEquipmentId() <= 0;

            Equipment duplicate = equipmentDAO.findByCode(equipment.getEquipmentCode().trim());
            if (duplicate != null
                    && (isNew || duplicate.getEquipmentId() != equipment.getEquipmentId())) {
                return OperationResult.failure("Equipment with this code already exists.");
            }

            if (!isNew) {
                int committed = equipmentDAO.getCommittedQuantity(equipment.getEquipmentId());
                if (equipment.getTotalQuantity() < committed) {
                    return OperationResult.failure(
                            "Total quantity cannot be lower than the "
                                    + committed + " unit(s) already committed to reservations.");
                }
            }

            String previousPath = equipment.getImagePath();
            String storedNewPath = null;

            if (newImage != null) {
                storedNewPath = imageStorageService.saveImage(newImage, "equipment");
                equipment.setImagePath(storedNewPath);
            } else if (removeImage) {
                equipment.setImagePath(null);
            }

            boolean saved = isNew
                    ? equipmentDAO.addEquipment(equipment)
                    : equipmentDAO.updateEquipment(equipment);

            if (!saved) {
                if (storedNewPath != null) {
                    imageStorageService.deleteImage(storedNewPath);
                }
                return OperationResult.failure("Failed to save the equipment. Please try again.");
            }

            if ((storedNewPath != null || removeImage)
                    && previousPath != null && !previousPath.isBlank()) {
                imageStorageService.deleteImage(previousPath);
            }

            return OperationResult.success(isNew
                    ? "Equipment added successfully."
                    : "Equipment updated successfully.");

        } catch (ImageStorageService.ImageStorageException exception) {
            return OperationResult.failure(exception.getMessage());
        } catch (SQLIntegrityConstraintViolationException exception) {
            return OperationResult.failure("Equipment with this code already exists.");
        } catch (Exception exception) {
            System.err.println("Equipment save error: " + exception.getMessage());
            return OperationResult.failure("Failed to save the equipment. Please try again.");
        }
    }

    @Override
    public OperationResult deleteEquipment(int equipmentId) {
        try {
            if (equipmentDAO.isReferencedByReservation(equipmentId)) {
                return OperationResult.failure(
                        "This equipment cannot be deleted because reservations reference it. "
                                + "Set its status to Inactive instead.");
            }
            Equipment existing = equipmentDAO.findById(equipmentId);
            if (existing == null) {
                return OperationResult.failure("The equipment could not be found.");
            }

            if (!equipmentDAO.deleteEquipment(equipmentId)) {
                return OperationResult.failure("Failed to delete the equipment. Please try again.");
            }

            if (existing.getImagePath() != null) {
                imageStorageService.deleteImage(existing.getImagePath());
            }
            return OperationResult.success("Equipment deleted successfully.");

        } catch (SQLIntegrityConstraintViolationException exception) {
            return OperationResult.failure(
                    "This equipment is still referenced by reservations and cannot be deleted.");
        } catch (Exception exception) {
            System.err.println("Equipment delete error: " + exception.getMessage());
            return OperationResult.failure("Failed to delete the equipment. Please try again.");
        }
    }

    @Override
    public OperationResult setEquipmentStatus(int equipmentId, String status) {
        try {
            return equipmentDAO.updateStatus(equipmentId, status)
                    ? OperationResult.success("Equipment status updated.")
                    : OperationResult.failure("Failed to update the equipment status.");
        } catch (Exception exception) {
            return OperationResult.failure("Failed to update the equipment status.");
        }
    }

    private String validateEquipment(Equipment equipment) {
        if (equipment.getEquipmentCode() == null || equipment.getEquipmentCode().isBlank()) {
            return "Please enter an equipment code.";
        }
        if (equipment.getEquipmentName() == null || equipment.getEquipmentName().isBlank()) {
            return "Please enter an equipment name.";
        }
        if (equipment.getCategoryId() <= 0) {
            return "Please select an equipment category.";
        }
        if (equipment.getTotalQuantity() < 0) {
            return "Total quantity cannot be negative.";
        }
        equipment.setEquipmentCode(equipment.getEquipmentCode().trim());
        equipment.setEquipmentName(equipment.getEquipmentName().trim());
        return null;
    }
}
