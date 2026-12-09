
package com.dssc.service.impl;

import com.dssc.dao.ClassroomDAO;
import com.dssc.model.Classroom;
import com.dssc.service.ClassroomService;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

public class ClassroomServiceImpl implements ClassroomService {

    private final ClassroomDAO classroomDAO;

    public ClassroomServiceImpl(ClassroomDAO classroomDAO) {
        this.classroomDAO = classroomDAO;
    }

    @Override
    public List<Classroom> getAllClassrooms() {
        try {
            return classroomDAO.getAllClassrooms();
        } catch (SQLException e) {
            System.err.println("Error retrieving classrooms: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public Classroom findById(int classroomId) {
        try {
            return classroomDAO.findById(classroomId);
        } catch (SQLException e) {
            System.err.println("Error finding classroom: " + e.getMessage());
            return null;
        }
    }

    @Override
    public Classroom findByCode(String classroomCode) {
        try {
            return classroomDAO.findByCode(classroomCode);
        } catch (SQLException e) {
            System.err.println("Error finding classroom code: " + e.getMessage());
            return null;
        }
    }

    @Override
    public boolean addClassroom(Classroom classroom) {
        try {
            return classroomDAO.addClassroom(classroom);
        } catch (SQLException e) {
            System.err.println("Error adding classroom: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean updateClassroom(Classroom classroom) {
        try {
            return classroomDAO.updateClassroom(classroom);
        } catch (SQLException e) {
            System.err.println("Error updating classroom: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean deleteClassroom(int classroomId) {
        try {
            return classroomDAO.deleteClassroom(classroomId);
        } catch (SQLException e) {
            System.err.println("Error deleting classroom: " + e.getMessage());
            return false;
        }
    }
}
