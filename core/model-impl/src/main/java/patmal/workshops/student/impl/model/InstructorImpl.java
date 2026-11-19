package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Workshop;

import java.util.ArrayList;
import java.util.List;

public class InstructorImpl extends PersonImpl implements Instructor {
    private final List<WorkshopImpl> workshops = new ArrayList<>();

    public InstructorImpl(String id, String name, String email) {
        super(id, name, email);
    }

    /** Returns a copy, so callers cannot change the internal state. */
    @Override
    public List<Workshop> getWorkshops() {
        return new ArrayList<>(workshops);
    }

    /** Internal bookkeeping - keeps the instructor side of the relation; use {@link WorkshopImpl#setInstructor}. */
    void addWorkshop(WorkshopImpl workshop) {
        if (!workshops.contains(workshop)) {
            workshops.add(workshop);
        }
    }

    void removeWorkshop(WorkshopImpl workshop) {
        workshops.remove(workshop);
    }
}
