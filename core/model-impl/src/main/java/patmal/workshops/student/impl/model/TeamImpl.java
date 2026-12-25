package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;

import java.util.ArrayList;
import java.util.List;

/**
 * A team: a group of students that registered together to one workshop.
 * <p>
 * The members and the workshop are given to the constructor and do not change as long as the team exists.
 * The relation team - student is kept on both sides, and only this class updates it: the constructor connects
 * the two sides, and {@link #releaseStudents} disconnects them when the team is deleted.
 */
public class TeamImpl implements Team {
    private final Integer id;
    private final String name;
    private final WorkshopImpl workshop;
    /** In the order in which the members were given. */
    private final List<StudentImpl> students = new ArrayList<>();

    /** Creates the team and puts every given student in it (both sides of the relation are updated). */
    public TeamImpl(Integer id, String name, WorkshopImpl workshop, List<StudentImpl> members) {
        this.id = id;
        this.name = name;
        this.workshop = workshop;
        for (StudentImpl student : members) {
            students.add(student);
            student.setTeam(this);
        }
    }

    /** Called when the team is deleted: every student becomes free, and the team is left without students. */
    public void releaseStudents() {
        for (StudentImpl student : students) {
            student.setTeam(null);
        }
        students.clear();
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    /** Returns a copy, so callers cannot change the internal list. */
    @Override
    public List<Student> getStudents() {
        return new ArrayList<>(students);
    }

    @Override
    public Workshop getWorkshop() {
        return workshop;
    }

    /** For log lines and debugging, for example {@code TeamImpl[1, Alpha]}. */
    @Override
    public String toString() {
        return "TeamImpl[" + id + ", " + name + "]";
    }
}
