package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;

import java.util.ArrayList;
import java.util.List;

/** A student. Team name, instructor and team mates are all derived from the student's team (null = free student). */
public class StudentImpl extends PersonImpl implements Student {
    private TeamImpl team;

    public StudentImpl(String id, String name, String email) {
        super(id, name, email);
    }

    @Override
    public String getTeamName() {
        return team == null ? null : team.getName();
    }

    @Override
    public Instructor getInstructor() {
        return team == null ? null : team.getWorkshop().getInstructor();
    }

    /** The other members of the team (never includes this student); empty for a free student. */
    @Override
    public List<Student> getTeamMates() {
        List<Student> mates = new ArrayList<>();
        if (team != null) {
            for (Student member : team.getStudents()) {
                if (member != this) {
                    mates.add(member);
                }
            }
        }
        return mates;
    }

    public boolean isFree() {
        return team == null;
    }

    /** Internal bookkeeping - called by {@link TeamImpl} when the student joins it. */
    void setTeam(TeamImpl team) {
        this.team = team;
    }
}
