package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.model.StudentImpl;

import java.util.ArrayList;
import java.util.List;

/** The rules about students: creates them and finds them. The data itself is kept in the repository. */
@Component
final class StudentManager {
    private static final Logger LOGGER = LogManager.getLogger(StudentManager.class);

    private final RepositoryManager repository;

    /** The container calls this constructor and passes in the repository bean. */
    @Autowired
    StudentManager(RepositoryManager repository) {
        this.repository = repository;
    }

    /** Creates and registers a new student. The request is checked completely before anything is stored. */
    StudentImpl create(String id, String name, String email) {
        Validation.requireNonNull(id, "student id");
        Validation.requireValidEmail(email);
        if (repository.findStudent(id) != null) {
            throw Validation.rejected(new ConflictException("Student already exists: " + id));
        }
        StudentImpl student = new StudentImpl(id, name, email);
        repository.saveStudent(student);
        LOGGER.info("Student created: {}", student);
        return student;
    }

    /** The student with this id, or {@code null} when there is no such student. */
    StudentImpl get(String id) {
        return repository.findStudent(id);
    }

    /** All the students in creation order (a new list on every call). */
    List<Student> getAll() {
        return new ArrayList<>(repository.findAllStudents());
    }

    /** The students that are not in any team, in creation order. */
    List<Student> getFree() {
        List<Student> free = new ArrayList<>();
        for (StudentImpl student : repository.findAllStudents()) {
            if (student.isFree()) {
                free.add(student);
            }
        }
        return free;
    }
}
