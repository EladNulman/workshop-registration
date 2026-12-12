package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.ArrayList;
import java.util.List;

/** The rules about workshops: creates them and connects them to instructors. The data is kept in the repository. */
@Component
final class WorkshopManager {
    private static final Logger LOGGER = LogManager.getLogger(WorkshopManager.class);

    private final RepositoryManager repository;

    /** The container calls this constructor and passes in the repository bean. */
    @Autowired
    WorkshopManager(RepositoryManager repository) {
        this.repository = repository;
    }

    /** Creates a workshop with the next id of the repository. A new workshop has no instructor. */
    WorkshopImpl create(String name, String description) {
        WorkshopImpl workshop = new WorkshopImpl(repository.nextWorkshopId(), name, description);
        repository.saveWorkshop(workshop);
        LOGGER.info("Workshop created: {}", workshop);
        return workshop;
    }

    /** The workshop with this id, or {@code null} when there is no such workshop. */
    WorkshopImpl get(Integer id) {
        return repository.findWorkshop(id);
    }

    /** All the workshops in creation order (a new list on every call). */
    List<Workshop> getAll() {
        return new ArrayList<>(repository.findAllWorkshops());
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
        WorkshopImpl known = repository.findWorkshop(workshop.getId());
        if (known != workshop) {
            throw Validation.rejected("Workshop does not belong to this system: " + workshop.getId());
        }
        return known;
    }
}
