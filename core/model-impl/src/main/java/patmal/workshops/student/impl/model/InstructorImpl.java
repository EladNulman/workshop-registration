package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Workshop;

import java.util.ArrayList;
import java.util.List;

/**
 * An instructor, and the workshops that the instructor teaches.
 * <p>
 * The relation instructor - workshop is kept on both sides (the workshop knows its instructor, the instructor knows
 * its workshops). To keep the two sides consistent, the list here is changed from one place only:
 * {@link WorkshopImpl#setInstructor}. That is why the two methods that change it are package-private.
 */
public class InstructorImpl extends PersonImpl implements Instructor {
    /** In the order in which the workshops were given to the instructor. */
    private final List<WorkshopImpl> workshops = new ArrayList<>();

    public InstructorImpl(String id, String name, String email) {
        super(id, name, email);
    }

    /** Returns a copy, so callers cannot change the internal list. */
    @Override
    public List<Workshop> getWorkshops() {
        return new ArrayList<>(workshops);
    }

    /** Called only by {@link WorkshopImpl#setInstructor}. Adding the same workshop twice has no effect. */
    void addWorkshop(WorkshopImpl workshop) {
        if (!workshops.contains(workshop)) {
            workshops.add(workshop);
        }
    }

    /** Called only by {@link WorkshopImpl#setInstructor}, when the workshop moves to another instructor. */
    void removeWorkshop(WorkshopImpl workshop) {
        workshops.remove(workshop);
    }
}
