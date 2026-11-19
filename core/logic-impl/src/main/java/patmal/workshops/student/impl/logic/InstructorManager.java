package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.student.impl.model.InstructorImpl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Holds the instructors of the system: creates them and finds them by id. */
final class InstructorManager {
    private static final Logger LOGGER = LogManager.getLogger(InstructorManager.class);

    /** id -> instructor. A LinkedHashMap remembers the creation order, which is the order of the lists we return. */
    private final Map<String, InstructorImpl> instructors = new LinkedHashMap<>();

    /** Creates and registers a new instructor. The request is checked completely before anything is stored. */
    InstructorImpl create(String id, String name, String email) {
        Validation.requireNonNull(id, "instructor id");
        Validation.requireValidEmail(email);
        if (instructors.containsKey(id)) {
            throw Validation.rejected("Instructor already exists: " + id);
        }
        InstructorImpl instructor = new InstructorImpl(id, name, email);
        instructors.put(id, instructor);
        LOGGER.info("Instructor created: {}", instructor);
        return instructor;
    }

    /** The instructor with this id, or {@code null} when there is no such instructor. */
    InstructorImpl get(String id) {
        return instructors.get(id);
    }

    /** All the instructors in creation order. A new list on every call, so the caller cannot change our map. */
    List<Instructor> getAll() {
        return new ArrayList<>(instructors.values());
    }

    /**
     * Makes sure that the given object is an instructor of this system - the very object that {@link #create}
     * returned, not just an object with a known id - and returns it as our own class.
     */
    InstructorImpl requireKnown(Instructor instructor) {
        Validation.requireNonNull(instructor, "instructor");
        InstructorImpl known = instructors.get(instructor.getId());
        if (known != instructor) {
            throw Validation.rejected("Instructor does not belong to this system: " + instructor.getId());
        }
        return known;
    }
}
