package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.model.StudentImpl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Holds the students of the system: creates them and finds them by id. */
final class StudentManager {
    private static final Logger LOGGER = LogManager.getLogger(StudentManager.class);

    /** id -> student, in creation order. */
    private final Map<String, StudentImpl> students = new LinkedHashMap<>();

    /** Creates and registers a new student. The request is checked completely before anything is stored. */
    StudentImpl create(String id, String name, String email) {
        Validation.requireNonNull(id, "student id");
        Validation.requireValidEmail(email);
        if (students.containsKey(id)) {
            throw Validation.rejected("Student already exists: " + id);
        }
        StudentImpl student = new StudentImpl(id, name, email);
        students.put(id, student);
        LOGGER.info("Student created: {}", student);
        return student;
    }

    /** The student with this id, or {@code null} when there is no such student. */
    StudentImpl get(String id) {
        return students.get(id);
    }

    /** All the students in creation order (a new list on every call). */
    List<Student> getAll() {
        return new ArrayList<>(students.values());
    }

    /** The students that are not in any team, in creation order. */
    List<Student> getFree() {
        List<Student> free = new ArrayList<>();
        for (StudentImpl student : students.values()) {
            if (student.isFree()) {
                free.add(student);
            }
        }
        return free;
    }
}
