package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Holds the workshops of the system: creates them, gives them their ids and connects them to instructors. */
final class WorkshopManager {
    private static final Logger LOGGER = LogManager.getLogger(WorkshopManager.class);

    /** id -> workshop, in creation order. */
    private final Map<Integer, WorkshopImpl> workshops = new LinkedHashMap<>();
    /**
     * The id of the next workshop. It is a field of the object and not static,
     * so every system counts its own workshops from 1.
     */
    private int nextId = 1;

    /** Creates a workshop with the next free id. A new workshop has no instructor. */
    WorkshopImpl create(String name, String description) {
        WorkshopImpl workshop = new WorkshopImpl(nextId++, name, description);
        workshops.put(workshop.getId(), workshop);
        LOGGER.info("Workshop created: {}", workshop);
        return workshop;
    }

    /** The workshop with this id, or {@code null} when there is no such workshop. */
    WorkshopImpl get(Integer id) {
        return workshops.get(id);
    }

    /** All the workshops in creation order (a new list on every call). */
    List<Workshop> getAll() {
        return new ArrayList<>(workshops.values());
    }

    /**
     * Makes the instructor the teacher of the workshop. If the workshop had another instructor, it moves:
     * {@link WorkshopImpl#setInstructor} updates both sides of the relation.
     *
     * @param instructor an instructor that was already checked to belong to this system
     */
    void assignInstructor(Workshop workshop, InstructorImpl instructor) {
        WorkshopImpl known = requireKnown(workshop);
        known.setInstructor(instructor);
        LOGGER.info("{} is now taught by {}", known, instructor);
    }

    /**
     * Makes sure that the given object is a workshop of this system - the very object that {@link #create}
     * returned, not just an object with a known id - and returns it as our own class.
     */
    WorkshopImpl requireKnown(Workshop workshop) {
        Validation.requireNonNull(workshop, "workshop");
        WorkshopImpl known = workshops.get(workshop.getId());
        if (known != workshop) {
            throw Validation.rejected("Workshop does not belong to this system: " + workshop.getId());
        }
        return known;
    }
}
