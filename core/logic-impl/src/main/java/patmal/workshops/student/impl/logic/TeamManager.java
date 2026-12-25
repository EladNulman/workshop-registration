package patmal.workshops.student.impl.logic;

import jakarta.annotation.PostConstruct;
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
 * The rules about teams: creates them, deletes them and answers the questions about them. The data is kept in the repository.
 * <p>
 * The limits of the system are checked here, when a team is created: the size of a team, and the number of
 * students of one instructor. The limits are settings: the server reads them from application.properties of the
 * app module, and without that file (the bridge) the defaults of the {@code @Value} expressions are used.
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
     * looks up the key in its environment: in the server that is first the command line (--key=value), then the
     * Java system properties (-D), then application.properties of the app module.
     * {@code ${key:default}} means: the value of the key, or the default when the key is missing.
     * The text value is converted to int by the container.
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
     * A lifecycle callback: the container calls it once, right after the bean was built and got all its values.
     * <p>
     * Settings that contradict each other are a mistake in the configuration, not a bad request, so they are
     * reported with an {@link IllegalStateException}. Thrown here, it stops the container from starting: nobody
     * can get a system that works with settings that make no sense.
     */
    @PostConstruct
    void checkSettings() {
        if (minTeamSize <= 0) {
            throw new IllegalStateException("team.min-students is " + minTeamSize
                    + ", but a team without students is never allowed");
        }
        if (maxTeamSize < minTeamSize) {
            throw new IllegalStateException("team.max-students (" + maxTeamSize
                    + ") is smaller than team.min-students (" + minTeamSize + ")");
        }
        if (maxStudentsPerInstructor < maxTeamSize) {
            throw new IllegalStateException("instructor.max-students (" + maxStudentsPerInstructor
                    + ") is smaller than team.max-students (" + maxTeamSize + "), so a team of the maximum size"
                    + " could never register");
        }
        LOGGER.info("Settings: a team has {} to {} students, and an instructor has at most {} students",
                minTeamSize, maxTeamSize, maxStudentsPerInstructor);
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
        // Step 1 - check everything. Nothing is changed until step 2.
        // The order of the checks is from the general to the specific: is the request itself fine, does everything
        // it names exist, does it conflict with the data, and only then - the rules of the system.
        Validation.requireValidName(name, "team name");
        Validation.requireNonNull(memberIds, "team members");
        Set<String> seenIds = new HashSet<>();
        for (String studentId : memberIds) {
            Validation.requireNonNull(studentId, "student id");
            if (!seenIds.add(studentId)) { // add returns false when the id is already in the set
                throw Validation.rejected(new InvalidRequestException("Student listed twice in the team: " + studentId));
            }
        }

        List<StudentImpl> members = new ArrayList<>();
        for (String studentId : memberIds) {
            StudentImpl student = repository.findStudent(studentId);
            if (student == null) {
                throw Validation.rejected(new NotFoundException("Unknown student: " + studentId));
            }
            members.add(student);
        }
        for (StudentImpl student : members) {
            if (!student.isFree()) {
                throw Validation.rejected(new ConflictException("Student is already in a team: " + student.getId()));
            }
        }

        // The size of the team. Below the minimum is also the empty team.
        if (members.size() < minTeamSize) {
            throw Validation.rejected(new RuleViolationException(
                    "Too few students in the team: " + members.size() + ", the minimum is " + minTeamSize));
        }
        if (members.size() > maxTeamSize) {
            throw Validation.rejected(new RuleViolationException(
                    "Too many students in the team: " + members.size() + ", the maximum is " + maxTeamSize));
        }

        // A team registers only to a workshop that already has an instructor.
        Instructor instructor = workshop.getInstructor();
        if (instructor == null) {
            throw Validation.rejected(new RuleViolationException("Workshop has no instructor yet: " + workshop.getId()));
        }

        // The students of the instructor, counted over all of the instructor's workshops, with the new team.
        // A student is in one team only, so nobody is counted twice.
        int studentsOfInstructor = getStudentsOfInstructor(instructor).size() + members.size();
        if (studentsOfInstructor > maxStudentsPerInstructor) {
            throw Validation.rejected(new RuleViolationException("Instructor " + instructor.getId() + " can have at most "
                    + maxStudentsPerInstructor + " students, and this team would bring them to " + studentsOfInstructor));
        }

        // Step 2 - everything is valid, so now it is safe to take an id and to change the students.
        TeamImpl team = new TeamImpl(repository.nextTeamId(), name, workshop, members);
        repository.saveTeam(team);
        LOGGER.info("Team created: {} in {} with the students {}", team, workshop, memberIds);
        return team;
    }

    /** Deletes the team: its students become free. The id is not used again, since the repository only counts up. */
    void delete(Integer id) {
        TeamImpl team = repository.findTeam(id);
        if (team == null) {
            throw Validation.rejected(new NotFoundException("Unknown team: " + id));
        }
        delete(team);
    }

    /** A part of deleting a workshop: all of its teams are deleted. */
    void deleteTeamsOfWorkshop(WorkshopImpl workshop) {
        for (TeamImpl team : repository.findAllTeams()) { // a copy, so deleting inside the loop is safe
            if (team.getWorkshop() == workshop) {
                delete(team);
            }
        }
    }

    private void delete(TeamImpl team) {
        team.releaseStudents();
        repository.deleteTeam(team.getId());
        LOGGER.info("Team deleted: {}", team);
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
