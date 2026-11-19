package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Workshop;

public class WorkshopImpl implements Workshop {
    private final Integer id;
    private final String name;
    private final String description;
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
     * Makes {@code newInstructor} the teacher of this workshop and keeps both sides of the relation consistent
     * (if the workshop had another instructor, it is removed from that instructor's list).
     */
    public void setInstructor(InstructorImpl newInstructor) {
        if (instructor == newInstructor) {
            return;
        }
        if (instructor != null) {
            instructor.removeWorkshop(this);
        }
        instructor = newInstructor;
        if (newInstructor != null) {
            newInstructor.addWorkshop(this);
        }
    }

    @Override
    public String toString() {
        return "WorkshopImpl[" + id + ", " + name + "]";
    }
}
