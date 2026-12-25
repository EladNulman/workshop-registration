package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A student.
 * <p>
 * Beyond the personal details a student stores the team and the preferred workshops. The team name, the instructor and
 * the team mates are all computed from it when they are asked for, so there is no duplicated data that could
 * become outdated. A student without a team ({@code team == null}) is a "free" student.
 */
public class StudentImpl extends PersonImpl implements Student {
    /** The team of the student; {@code null} as long as the student is free. */
    private TeamImpl team;
    /**
     * The workshops the student would like to join - a set, so no workshop is in it twice.
     * The relation is stored only here; the students that prefer a workshop are found by going over the students.
     */
    private final Set<WorkshopImpl> preferredWorkshops = new LinkedHashSet<>();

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

    /** A new list on every call; empty when the student has no preferences. */
    @Override
    public List<Integer> getPreferredWorkshopIds() {
        List<Integer> ids = new ArrayList<>();
        for (WorkshopImpl workshop : preferredWorkshops) {
            ids.add(workshop.getId());
        }
        return ids;
    }

    /** Replaces all the preferences. */
    public void setPreferredWorkshops(List<WorkshopImpl> workshops) {
        preferredWorkshops.clear();
        preferredWorkshops.addAll(workshops);
    }

    /** Has no effect when the workshop is not among the preferences. */
    public void removePreferredWorkshop(WorkshopImpl workshop) {
        preferredWorkshops.remove(workshop);
    }

    /** Called only by {@link TeamImpl}: when the student is put into a team, and with null when it is deleted. */
    void setTeam(TeamImpl team) {
        this.team = team;
    }
}
