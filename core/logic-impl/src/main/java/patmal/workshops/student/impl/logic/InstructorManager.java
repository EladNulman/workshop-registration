package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.student.impl.model.InstructorImpl;

import java.util.ArrayList;
import java.util.List;

/** The rules about instructors: creates them and finds them. The data itself is kept in the repository. */
@Component
final class InstructorManager {
    private static final Logger LOGGER = LogManager.getLogger(InstructorManager.class);

    private final RepositoryManager repository;

    /** The container calls this constructor and passes in the repository bean. */
    @Autowired
    InstructorManager(RepositoryManager repository) {
        this.repository = repository;
    }

    /** Creates and registers a new instructor. The request is checked completely before anything is stored. */
    InstructorImpl create(String id, String name, String email) {
        Validation.requireValidPersonId(id, "instructor id");
        Validation.requireValidName(name, "instructor name");
        Validation.requireValidEmail(email);
        if (repository.findInstructor(id) != null) {
            throw Validation.rejected(new ConflictException("Instructor already exists: " + id));
        }
        InstructorImpl instructor = new InstructorImpl(id, name, email);
        repository.saveInstructor(instructor);
        LOGGER.info("Instructor created: {}", instructor);
        return instructor;
    }

    /** The instructor with this id, or {@code null} when there is no such instructor. */
    InstructorImpl get(String id) {
        return repository.findInstructor(id);
    }

    /** All the instructors in creation order (a new list on every call). */
    List<Instructor> getAll() {
        return new ArrayList<>(repository.findAllInstructors());
    }

    /**
     * Makes sure that the given object is an instructor of this system - the very object that {@link #create}
     * returned, not just an object with a known id - and returns it as our own class.
     */
    InstructorImpl requireKnown(Instructor instructor) {
        Validation.requireNonNull(instructor, "instructor");
        InstructorImpl known = repository.findInstructor(instructor.getId());
        if (known != instructor) {
            throw Validation.rejected(new NotFoundException("Unknown instructor: " + instructor.getId()));
        }
        return known;
    }
}
