package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Workshop;

/**
 * A workshop. It is created without an instructor; the instructor is given later with {@link #setInstructor}.
 */
public class WorkshopImpl implements Workshop {
    private final Integer id;
    private final String name;
    private final String description;
    /** {@code null} as long as no instructor was associated with the workshop. */
    private InstructorImpl instructor;

    public WorkshopImpl(Integer id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public Instructor getInstructor() {
        return instructor;
    }

    /**
     * Makes {@code newInstructor} the teacher of this workshop.
     * <p>
     * This is the single place that updates the relation instructor - workshop, and it updates both sides:
     * the workshop is removed from the list of the previous instructor (if there was one) and added to the list
     * of the new one.
     */
    public void setInstructor(InstructorImpl newInstructor) {
        if (instructor == newInstructor) {
            return; // nothing changes
        }
        if (instructor != null) {
            instructor.removeWorkshop(this);
        }
        instructor = newInstructor;
        if (newInstructor != null) {
            newInstructor.addWorkshop(this);
        }
    }

    /** For log lines and debugging, for example {@code WorkshopImpl[1, Java Workshop]}. */
    @Override
    public String toString() {
        return "WorkshopImpl[" + id + ", " + name + "]";
    }
}
