package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        Validation.requireValidPersonId(id, "student id");
        Validation.requireValidName(name, "student name");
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

    // ---------------------------------------------------------------- preferences

    /**
     * Replaces all the preferences of the student. An empty list removes them.
     * <p>
     * All or nothing: every workshop is checked first, so a rejected request leaves the preferences as they were.
     */
    StudentImpl updatePreferences(String studentId, List<Integer> workshopIds) {
        Validation.requireNonNull(workshopIds, "preferred workshops");
        Set<Integer> seenIds = new HashSet<>();
        for (Integer workshopId : workshopIds) {
            Validation.requireNonNull(workshopId, "preferred workshop id");
            if (!seenIds.add(workshopId)) { // add returns false when the id is already in the set
                throw Validation.rejected(new InvalidRequestException("Workshop listed twice in the preferences: " + workshopId));
            }
        }

        StudentImpl student = repository.findStudent(studentId);
        if (student == null) {
            throw Validation.rejected(new NotFoundException("Unknown student: " + studentId));
        }
        List<WorkshopImpl> workshops = new ArrayList<>();
        for (Integer workshopId : workshopIds) {
            WorkshopImpl workshop = repository.findWorkshop(workshopId);
            if (workshop == null) {
                throw Validation.rejected(new NotFoundException("Unknown workshop: " + workshopId));
            }
            workshops.add(workshop);
        }

        student.setPreferredWorkshops(workshops);
        LOGGER.info("{} now prefers the workshops {}", student, workshopIds);
        return student;
    }

    /** The other side of the same relation: the students that prefer this workshop, in creation order. */
    List<Student> getInterestedIn(Integer workshopId) {
        List<Student> interested = new ArrayList<>();
        for (StudentImpl student : repository.findAllStudents()) {
            if (student.getPreferredWorkshopIds().contains(workshopId)) {
                interested.add(student);
            }
        }
        return interested;
    }

    /** A part of deleting a workshop: it disappears from the preferences of every student. */
    void removeFromPreferences(WorkshopImpl workshop) {
        for (StudentImpl student : repository.findAllStudents()) {
            student.removePreferredWorkshop(workshop);
        }
    }
}
