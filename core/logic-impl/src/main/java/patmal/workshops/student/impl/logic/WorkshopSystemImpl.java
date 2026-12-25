package patmal.workshops.student.impl.logic;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.io.File;
import java.util.List;

/**
 * The implementation of {@link WorkshopSystem} - the facade: the single entry point of the registration system.
 * <p>
 * This class is intentionally thin. It holds no data and no rules of its own - every method passes the work on
 * to the manager that is responsible for that area:
 * <ul>
 *   <li>{@link InstructorManager}, {@link StudentManager}, {@link WorkshopManager}, {@link TeamManager} -
 *       each one holds the rules about its area.</li>
 *   <li>{@link ExportManager} - writes the data of the system to JSON files.</li>
 *   <li>{@link ImportManager} - registers students from a CSV file.</li>
 * </ul>
 * Below the managers there is the {@link RepositoryManager}: the only place where the data is stored.
 * The rules that are true for the whole system:
 * <ul>
 *   <li>An invalid request throws {@link IllegalArgumentException}; its subclass tells the kind of the failure
 *       (see {@link Validation}). A request is checked completely before
 *       anything is changed, so a rejected request leaves the system exactly as it was.
 *       (One exception, required by the exercise: when a line of an imported CSV file is rejected,
 *       the students of the lines before it stay registered.)</li>
 *   <li>Looking for a key that does not exist is not an error: {@code getX(id)} returns {@code null} and
 *       {@code getStudentsOfX(id)} returns an empty list.</li>
 *   <li>Returned lists are always new lists and never {@code null}.</li>
 *   <li>A file that cannot be read or written throws {@link java.io.UncheckedIOException}.</li>
 * </ul>
 * <p>
 * Threads: a web server handles several requests at once, so every method is {@code synchronized} - the operations
 * of the system run one at a time. The lock is the facade object itself, and that is part of the design: a caller
 * that needs a few steps to be one unit (find an object, change it, read it) holds the same lock with
 * {@code synchronized (system) { ... }}, as the controllers of the server do.
 * <p>
 * Logging: every creation and deletion is written to the log at info level by the manager that did it, and every request
 * that is rejected as invalid at warn level by {@link Validation#rejected}.
 * <p>
 * Building the system: this class, the managers and the repository are beans - the Spring container creates
 * them and connects them (see {@link WorkshopSystemConfig}). Nobody creates them with new: the class and its
 * constructor are not public, and the outside world gets the system from the container, as a {@link WorkshopSystem}.
 * Every container creates its own beans, so every container holds a separate, empty system.
 */
@Component
class WorkshopSystemImpl implements WorkshopSystem {
    private final InstructorManager instructors;
    private final StudentManager students;
    private final WorkshopManager workshops;
    private final TeamManager teams;
    private final ExportManager exportManager;
    private final ImportManager importManager;

    /**
     * Dependency injection: the facade does not create the managers, it only declares them as parameters.
     * The container creates every manager first (with the repository it needs) and passes them in.
     */
    @Autowired
    WorkshopSystemImpl(InstructorManager instructors, StudentManager students, WorkshopManager workshops,
                       TeamManager teams, ExportManager exportManager, ImportManager importManager) {
        this.instructors = instructors;
        this.students = students;
        this.workshops = workshops;
        this.teams = teams;
        this.exportManager = exportManager;
        this.importManager = importManager;
    }

    // ---------------------------------------------------------------- creating

    @Override
    public synchronized Instructor createInstructor(String id, String name, String email) {
        return instructors.create(id, name, email);
    }

    @Override
    public synchronized Student createStudent(String id, String name, String email) {
        return students.create(id, name, email);
    }

    @Override
    public synchronized Workshop createWorkshop(String name, String description) {
        return workshops.create(name, description);
    }

    @Override
    public synchronized void associateWorkshopWithInstructor(Instructor instructor, Workshop workshop) {
        // Two managers take part: the first checks the instructor, the second checks the workshop and connects them.
        InstructorImpl knownInstructor = instructors.requireKnown(instructor);
        workshops.assignInstructor(workshop, knownInstructor);
    }

    @Override
    public synchronized Team createTeam(String name, Workshop workshop, List<String> members) {
        WorkshopImpl knownWorkshop = workshops.requireKnown(workshop);
        return teams.create(name, knownWorkshop, members);
    }

    @Override
    public synchronized Student updateStudentPreferences(String studentId, List<Integer> workshopIds) {
        return students.updatePreferences(studentId, workshopIds);
    }

    // ---------------------------------------------------------------- deleting (new in API 3.0)

    @Override
    public synchronized void deleteWorkshop(Integer id) {
        workshops.delete(id);
    }

    @Override
    public synchronized void deleteTeam(Integer id) {
        teams.delete(id);
    }

    // ---------------------------------------------------------------- querying

    @Override
    public synchronized List<Instructor> getInstructors() {
        return instructors.getAll();
    }

    @Override
    public synchronized Instructor getInstructor(String id) {
        return instructors.get(id);
    }

    @Override
    public synchronized List<Student> getStudents() {
        return students.getAll();
    }

    @Override
    public synchronized Student getStudent(String id) {
        return students.get(id);
    }

    @Override
    public synchronized List<Workshop> getWorkshops() {
        return workshops.getAll();
    }

    @Override
    public synchronized Workshop getWorkshop(Integer id) {
        return workshops.get(id);
    }

    @Override
    public synchronized List<Team> getTeams() {
        return teams.getAll();
    }

    @Override
    public synchronized Team getTeam(Integer id) {
        return teams.get(id);
    }

    @Override
    public synchronized List<Student> getFreeStudents() {
        return students.getFree();
    }

    @Override
    public synchronized List<Student> getStudentsOfInstructor(String instructorId) {
        // An unknown id gives null here, and the team manager answers null with an empty list.
        return teams.getStudentsOfInstructor(instructors.get(instructorId));
    }

    @Override
    public synchronized List<Student> getStudentsOfWorkshop(Integer workshopId) {
        return teams.getStudentsOfWorkshop(workshops.get(workshopId));
    }

    @Override
    public synchronized List<Student> getStudentsInterestedInWorkshop(Integer workshopId) {
        return students.getInterestedIn(workshopId);
    }

    // ---------------------------------------------------------------- files (new in API 2.0)

    @Override
    public synchronized void exportInstructorsDataToJson(File targetFileName) {
        exportManager.exportInstructors(targetFileName);
    }

    @Override
    public synchronized void exportStudentsDataToJson(File targetFileName) {
        exportManager.exportStudents(targetFileName);
    }

    @Override
    public synchronized void exportTeamsDataToJson(File targetFileName) {
        exportManager.exportTeams(targetFileName);
    }

    /** The bonus: the interface has a default implementation that throws, and here it is replaced by a real one. */
    @Override
    public synchronized List<Student> importStudentDataFromFile(File source) {
        return importManager.importStudents(source);
    }
}
