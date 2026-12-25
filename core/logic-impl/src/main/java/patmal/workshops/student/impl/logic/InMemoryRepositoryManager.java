package patmal.workshops.student.impl.logic;

import jakarta.annotation.PreDestroy;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Repository;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@link RepositoryManager} that keeps the data in memory, in maps (as the managers did until EX2).
 * <p>
 * Every map is a {@link LinkedHashMap}: it finds an object by its id at once, and it remembers the order in
 * which the objects were saved, which is the order of the lists we return.
 * <p>
 * {@code @Repository} marks it as a bean (a kind of {@code @Component} for classes that store data): the container
 * creates one object of it, and passes this same object to every manager that asks for a {@link RepositoryManager}.
 * <p>
 * The fields are not static: every container creates its own repository, so every system has its own data and
 * counts its own ids from 1.
 */
@Repository
final class InMemoryRepositoryManager implements RepositoryManager {
    private static final Logger LOGGER = LogManager.getLogger(InMemoryRepositoryManager.class);

    private final Map<String, InstructorImpl> instructors = new LinkedHashMap<>();
    private final Map<String, StudentImpl> students = new LinkedHashMap<>();
    private final Map<Integer, WorkshopImpl> workshops = new LinkedHashMap<>();
    private final Map<Integer, TeamImpl> teams = new LinkedHashMap<>();

    /** The id that the next new workshop gets. */
    private int nextWorkshopId = 1;
    /** The id that the next new team gets. */
    private int nextTeamId = 1;

    /**
     * Bonus: a lifecycle callback. The container calls it once, when it is closed - just before the bean ends
     * its life. Since the data lives only in memory, this is the last moment to see what the system held.
     */
    @PreDestroy
    void logContentOnClose() {
        LOGGER.info("The container is closing. The system holds {} students, {} teams and {} workshops",
                students.size(), teams.size(), workshops.size());
    }

    // ---------------------------------------------------------------- instructors

    @Override
    public void saveInstructor(InstructorImpl instructor) {
        instructors.put(instructor.getId(), instructor);
    }

    @Override
    public InstructorImpl findInstructor(String id) {
        return instructors.get(id);
    }

    @Override
    public List<InstructorImpl> findAllInstructors() {
        return new ArrayList<>(instructors.values()); // a new list, so the caller cannot change our map
    }

    // ---------------------------------------------------------------- students

    @Override
    public void saveStudent(StudentImpl student) {
        students.put(student.getId(), student);
    }

    @Override
    public StudentImpl findStudent(String id) {
        return students.get(id);
    }

    @Override
    public List<StudentImpl> findAllStudents() {
        return new ArrayList<>(students.values());
    }

    // ---------------------------------------------------------------- workshops

    @Override
    public int nextWorkshopId() {
        return nextWorkshopId++; // returns the current value, then moves the counter on
    }

    @Override
    public void saveWorkshop(WorkshopImpl workshop) {
        workshops.put(workshop.getId(), workshop);
    }

    @Override
    public WorkshopImpl findWorkshop(Integer id) {
        return workshops.get(id);
    }

    @Override
    public List<WorkshopImpl> findAllWorkshops() {
        return new ArrayList<>(workshops.values());
    }

    @Override
    public void deleteWorkshop(Integer id) {
        workshops.remove(id); // the counter does not go back, so the id is never used again
    }

    // ---------------------------------------------------------------- teams

    @Override
    public int nextTeamId() {
        return nextTeamId++;
    }

    @Override
    public void saveTeam(TeamImpl team) {
        teams.put(team.getId(), team);
    }

    @Override
    public TeamImpl findTeam(Integer id) {
        return teams.get(id);
    }

    @Override
    public List<TeamImpl> findAllTeams() {
        return new ArrayList<>(teams.values());
    }

    @Override
    public void deleteTeam(Integer id) {
        teams.remove(id);
    }
}
