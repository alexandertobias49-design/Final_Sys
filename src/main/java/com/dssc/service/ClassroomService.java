
package com.dssc.service;

import com.dssc.model.Classroom;
import java.util.List;

public interface ClassroomService {

    List<Classroom> getAllClassrooms();

    Classroom findById(int classroomId);

    Classroom findByCode(String classroomCode);

    boolean addClassroom(Classroom classroom);

    boolean updateClassroom(Classroom classroom);

    boolean deleteClassroom(int classroomId);
}
