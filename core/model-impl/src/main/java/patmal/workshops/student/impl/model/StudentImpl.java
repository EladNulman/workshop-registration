package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;

import java.util.ArrayList;
import java.util.List;

/**
 * A student.
 * <p>
 * The only thing a student stores beyond the personal details is the team. The team name, the instructor and
 * the team mates are all computed from it when they are asked for, so there is no duplicated data that could
 * become outdated. A student without a team ({@code team == null}) is a "free" student.
 */
public class StudentImpl extends PersonImpl implements Student {
    /** The team of the student; {@code null} as long as the student is free. */
    private TeamImpl team;

    public StudentImpl(String id, String name, String email) {
        super(id, name, email);
    }

    /** The name of the student's team, or {@code null} for a free student. */
    @Override
    public String getTeamName() {
        return team == null ? null : team.getName();
    }

    /**
     * The instructor of the workshop that the student's team belongs to.
     * {@code null} for a free student, and also when that workshop has no instructor yet.
     */
    @Override
    public Instructor getInstructor() {
        return team == null ? null : team.getWorkshop().getInstructor();
    }

    /** The other members of the team (never this student). An empty list for a free student. */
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

    /** A free student is a student that is not in any team. */
    public boolean isFree() {
        return team == null;
    }

    /** Called only by {@link TeamImpl}, when the student is put into a team. */
    void setTeam(TeamImpl team) {
        this.team = team;
    }
}
