package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The rules about teams: creates them and answers the questions about them. The data is kept in the repository.
 * <p>
 * The limits of the system are checked here, when a team is created: the size of a team, and the number of
 * students of one instructor. The limits are settings: they are written in application.properties, not in the code.
 */
@Component
final class TeamManager {
    private static final Logger LOGGER = LogManager.getLogger(TeamManager.class);

    private final RepositoryManager repository;
    /** The fewest students that a team may have. */
    private final int minTeamSize;
    /** The most students that a team may have. */
    private final int maxTeamSize;
    /** The most students that one instructor may have, counted over all the workshops of the instructor. */
    private final int maxStudentsPerInstructor;

    /**
     * The container calls this constructor. It passes in the repository bean, and for every {@code @Value} it
     * looks up the key in its environment (application.properties). {@code ${key:default}} means: the value of
     * the key, or the default when the key is missing. The text of the file is converted to int by the container.
     */
    @Autowired
    TeamManager(RepositoryManager repository,
                @Value("${team.min-students:1}") int minTeamSize,
                @Value("${team.max-students:3}") int maxTeamSize,
                @Value("${instructor.max-students:5}") int maxStudentsPerInstructor) {
        this.repository = repository;
        this.minTeamSize = minTeamSize;
        this.maxTeamSize = maxTeamSize;
        this.maxStudentsPerInstructor = maxStudentsPerInstructor;
    }

    /**
     * Creates a team of the given students in the given workshop.
     * <p>
     * All or nothing: the whole request is checked first, and only when it is valid an id is taken and the
     * students are put into the team. A rejected request changes nothing and does not use an id.
     *
     * @param workshop  a workshop that was already checked to belong to this system
     * @param memberIds the ids of the students of the team
     */
    TeamImpl create(String name, WorkshopImpl workshop, List<String> memberIds) {
        // getTeamName() == null means "a free student", so a team without a name would look like no team at all.
        Validation.requireNonNull(name, "team name");
        Validation.requireNonNull(memberIds, "team members");

        // The size of the team. Below the minimum is also the empty team.
        if (memberIds.size() < minTeamSize) {
            throw Validation.rejected("A team must have at least " + minTeamSize + " students, not " + memberIds.size());
        }
        if (memberIds.size() > maxTeamSize) {
            throw Validation.rejected("A team can have at most " + maxTeamSize + " students, not " + memberIds.size());
        }

        // A team registers only to a workshop that already has an instructor.
        Instructor instructor = workshop.getInstructor();
        if (instructor == null) {
            throw Validation.rejected("Workshop has no instructor yet: " + workshop.getId());
        }

        // Step 1 - check every member. Nothing is changed in this loop.
        List<StudentImpl> members = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (String studentId : memberIds) {
            if (!seenIds.add(studentId)) { // add returns false when the id is already in the set
                throw Validation.rejected("Student listed twice in the team: " + studentId);
            }
            StudentImpl student = repository.findStudent(studentId);
            if (student == null) {
                throw Validation.rejected("Unknown student: " + studentId);
            }
            if (!student.isFree()) {
                throw Validation.rejected("Student is already in a team: " + studentId);
            }
            members.add(student);
        }

        // The students of the instructor, counted over all of the instructor's workshops, with the new team.
        // A student is in one team only, so nobody is counted twice.
        int studentsOfInstructor = getStudentsOfInstructor(instructor).size() + members.size();
        if (studentsOfInstructor > maxStudentsPerInstructor) {
            throw Validation.rejected("Instructor " + instructor.getId() + " can have at most "
                    + maxStudentsPerInstructor + " students, and this team would bring them to " + studentsOfInstructor);
        }

        // Step 2 - everything is valid, so now it is safe to take an id and to change the students.
        TeamImpl team = new TeamImpl(repository.nextTeamId(), name, workshop, members);
        repository.saveTeam(team);
        LOGGER.info("Team created: {} in {} with the students {}", team, workshop, memberIds);
        return team;
    }

    /** The team with this id, or {@code null} when there is no such team. */
    TeamImpl get(Integer id) {
        return repository.findTeam(id);
    }

    /** All the teams in creation order (a new list on every call). */
    List<Team> getAll() {
        return new ArrayList<>(repository.findAllTeams());
    }

    /** The teams that are registered to the given workshop, in creation order. */
    List<Team> getTeamsOfWorkshop(Workshop workshop) {
        List<Team> result = new ArrayList<>();
        for (TeamImpl team : repository.findAllTeams()) {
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
        for (TeamImpl team : repository.findAllTeams()) {
            if (team.getWorkshop().getInstructor() == instructor) {
                result.addAll(team.getStudents());
            }
        }
        return result;
    }
}
