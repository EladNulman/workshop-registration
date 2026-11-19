package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Holds the teams of the system: creates them, gives them their ids and answers the questions about them. */
final class TeamManager {
    private static final Logger LOGGER = LogManager.getLogger(TeamManager.class);

    /** id -> team, in creation order. */
    private final Map<Integer, TeamImpl> teams = new LinkedHashMap<>();
    /** The id of the next team (not static: every system counts its own teams from 1). */
    private int nextId = 1;
    /** Needed to turn the student ids of a new team into the students themselves. */
    private final StudentManager students;

    TeamManager(StudentManager students) {
        this.students = students;
    }

    /**
     * Creates a team of the given students in the given workshop.
     * <p>
     * All or nothing: every member is checked first, and only when the whole request is valid an id is taken
     * and the students are put into the team. A rejected request changes nothing and does not use an id.
     *
     * @param workshop  a workshop that was already checked to belong to this system
     * @param memberIds the ids of the students of the team
     */
    TeamImpl create(String name, WorkshopImpl workshop, List<String> memberIds) {
        // getTeamName() == null means "a free student", so a team without a name would look like no team at all.
        Validation.requireNonNull(name, "team name");
        Validation.requireNonNull(memberIds, "team members");
        if (memberIds.isEmpty()) {
            throw Validation.rejected("A team must have at least one member");
        }

        // Step 1 - check every member. Nothing is changed in this loop.
        List<StudentImpl> members = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (String studentId : memberIds) {
            if (!seenIds.add(studentId)) { // add returns false when the id is already in the set
                throw Validation.rejected("Student listed twice in the team: " + studentId);
            }
            StudentImpl student = students.get(studentId);
            if (student == null) {
                throw Validation.rejected("Unknown student: " + studentId);
            }
            if (!student.isFree()) {
                throw Validation.rejected("Student is already in a team: " + studentId);
            }
            members.add(student);
        }

        // Step 2 - everything is valid, so now it is safe to take an id and to change the students.
        TeamImpl team = new TeamImpl(nextId++, name, workshop, members);
        teams.put(team.getId(), team);
        LOGGER.info("Team created: {} in {} with the students {}", team, workshop, memberIds);
        return team;
    }

    /** The team with this id, or {@code null} when there is no such team. */
    TeamImpl get(Integer id) {
        return teams.get(id);
    }

    /** All the teams in creation order (a new list on every call). */
    List<Team> getAll() {
        return new ArrayList<>(teams.values());
    }

    /** The teams that are registered to the given workshop, in creation order. */
    List<Team> getTeamsOfWorkshop(Workshop workshop) {
        List<Team> result = new ArrayList<>();
        for (TeamImpl team : teams.values()) {
            if (team.getWorkshop() == workshop) {
                result.add(team);
            }
        }
        return result;
    }

    /**
     * The students of all the teams of the given workshop.
     *
     * @param workshop may be {@code null} (the caller did not find such a workshop) - the answer is then empty
     */
    List<Student> getStudentsOfWorkshop(Workshop workshop) {
        List<Student> result = new ArrayList<>();
        if (workshop == null) {
            return result;
        }
        for (Team team : getTeamsOfWorkshop(workshop)) {
            result.addAll(team.getStudents());
        }
        return result;
    }

    /**
     * The students of all the teams whose workshop is taught by the given instructor.
     *
     * @param instructor may be {@code null} (the caller did not find such an instructor) - the answer is then empty
     */
    List<Student> getStudentsOfInstructor(Instructor instructor) {
        List<Student> result = new ArrayList<>();
        if (instructor == null) {
            // Without this check, null would "match" every workshop that has no instructor yet.
            return result;
        }
        for (TeamImpl team : teams.values()) {
            if (team.getWorkshop().getInstructor() == instructor) {
                result.addAll(team.getStudents());
            }
        }
        return result;
    }
}
