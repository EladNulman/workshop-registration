package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;

import java.util.ArrayList;
import java.util.List;

public class TeamImpl implements Team {
    private final Integer id;
    private final String name;
    private final WorkshopImpl workshop;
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

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    /** Returns a copy, so callers cannot change the internal state. */
    @Override
    public List<Student> getStudents() {
        return new ArrayList<>(students);
    }

    @Override
    public Workshop getWorkshop() {
        return workshop;
    }

    @Override
    public String toString() {
        return "TeamImpl[" + id + ", " + name + "]";
    }
}
