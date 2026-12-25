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

/** The rules about workshops: creates them, connects them to instructors and deletes them. The data is kept in the repository. */
@Component
final class WorkshopManager {
    private static final Logger LOGGER = LogManager.getLogger(WorkshopManager.class);

    private final RepositoryManager repository;
    private final TeamManager teams;
    private final StudentManager students;

    /** The container passes in the repository, and the two managers that take part in deleting a workshop. */
    @Autowired
    WorkshopManager(RepositoryManager repository, TeamManager teams, StudentManager students) {
        this.repository = repository;
        this.teams = teams;
        this.students = students;
    }

    /** Creates a workshop with the next id of the repository. A new workshop has no instructor. */
    WorkshopImpl create(String name, String description) {
        Validation.requireValidName(name, "workshop name");
        Validation.requireMaxLength(description, Limits.MAX_DESCRIPTION_LENGTH, "workshop description");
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
     * Makes the instructor the teacher of the workshop. A workshop has one instructor, which cannot be replaced
     * (new in EX4: until now the workshop moved to the new instructor).
     *
     * @param instructor an instructor that was already checked to belong to this system
     */
    void assignInstructor(Workshop workshop, InstructorImpl instructor) {
        WorkshopImpl known = requireKnown(workshop);
        if (known.getInstructor() != null) {
            throw Validation.rejected(new ConflictException("Workshop " + known.getId() + " already has an instructor: "
                    + known.getInstructor().getId()));
        }
        known.setInstructor(instructor);
        LOGGER.info("{} is now taught by {}", known, instructor);
    }

    /**
     * Deletes the workshop, and everything that depends on it: its teams are deleted (their students become free),
     * it leaves the preferences of every student, and it leaves the workshops of its instructor.
     * No student and no instructor is deleted.
     */
    void delete(Integer id) {
        WorkshopImpl workshop = repository.findWorkshop(id);
        if (workshop == null) {
            throw Validation.rejected(new NotFoundException("Unknown workshop: " + id));
        }
        teams.deleteTeamsOfWorkshop(workshop);
        students.removeFromPreferences(workshop);
        workshop.setInstructor(null);
        repository.deleteWorkshop(id);
        LOGGER.info("Workshop deleted: {}", workshop);
    }

    /**
     * Makes sure that the given object is a workshop of this system - the very object that {@link #create}
     * returned, not just an object with a known id - and returns it as our own class.
     */
    WorkshopImpl requireKnown(Workshop workshop) {
        Validation.requireNonNull(workshop, "workshop");
        WorkshopImpl known = repository.findWorkshop(workshop.getId());
        if (known != workshop) {
            throw Validation.rejected(new NotFoundException("Unknown workshop: " + workshop.getId()));
        }
        return known;
    }
}
