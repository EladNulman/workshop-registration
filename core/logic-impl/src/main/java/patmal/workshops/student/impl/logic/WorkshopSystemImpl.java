package patmal.workshops.student.impl.logic;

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
 * The implementation of {@link WorkshopSystem}: the single entry point of the registration system.
 * <p>
 * This class is intentionally thin. It holds no data and no rules of its own - every method passes the work on
 * to the small class that is responsible for that area:
 * <ul>
 *   <li>{@link InstructorManager}, {@link StudentManager}, {@link WorkshopManager}, {@link TeamManager} -
 *       each one holds the rules about its area.</li>
 *   <li>{@link ExportManager} - writes the data of the system to JSON files.</li>
 *   <li>{@link ImportManager} - registers students from a CSV file.</li>
 * </ul>
 * Below the managers there is the {@link RepositoryManager}: the only place where the data is stored.
 * The rules that are true for the whole system:
 * <ul>
 *   <li>An invalid request throws {@link IllegalArgumentException}. A request is checked completely before
 *       anything is changed, so a rejected request leaves the system exactly as it was.
 *       (One exception, required by the exercise: when a line of an imported CSV file is rejected,
 *       the students of the lines before it stay registered.)</li>
 *   <li>Looking for a key that does not exist is not an error: {@code getX(id)} returns {@code null} and
 *       {@code getStudentsOfX(id)} returns an empty list.</li>
 *   <li>Returned lists are always new lists and never {@code null}.</li>
 *   <li>A file that cannot be read or written throws {@link java.io.UncheckedIOException}.</li>
 * </ul>
 * <p>
 * Logging: every creation is written to the log at info level by the manager that did it, and every request
 * that is rejected as invalid at warn level by {@link Validation#rejected}.
 * <p>
 * The repository and the managers are created here, in the object itself (not static), so every
 * {@code WorkshopSystemImpl} is a separate, empty system with its own ids. All the managers get the same repository.
 */
public class WorkshopSystemImpl implements WorkshopSystem {
    private final RepositoryManager repository = new InMemoryRepositoryManager();
    private final InstructorManager instructors = new InstructorManager(repository);
    private final StudentManager students = new StudentManager(repository);
    private final WorkshopManager workshops = new WorkshopManager(repository);
    // The limits of the system (min / max students in a team, max students per instructor).
    // They are written here for now; the next step moves them to a settings file.
    private final TeamManager teams = new TeamManager(repository, 1, 3, 5);
    private final ExportManager exportManager = new ExportManager(instructors, students, teams);
    private final ImportManager importManager = new ImportManager(students);

    /** The tester (and anyone else) creates the system with this public constructor without parameters. */
    public WorkshopSystemImpl() {
    }

    // ---------------------------------------------------------------- creating

    @Override
    public Instructor createInstructor(String id, String name, String email) {
        return instructors.create(id, name, email);
    }

    @Override
    public Student createStudent(String id, String name, String email) {
        return students.create(id, name, email);
    }

    @Override
    public Workshop createWorkshop(String name, String description) {
        return workshops.create(name, description);
    }

    @Override
    public void associateWorkshopWithInstructor(Instructor instructor, Workshop workshop) {
        // Two managers take part: the first checks the instructor, the second checks the workshop and connects them.
        InstructorImpl knownInstructor = instructors.requireKnown(instructor);
        workshops.assignInstructor(workshop, knownInstructor);
    }

    @Override
    public Team createTeam(String name, Workshop workshop, List<String> members) {
        WorkshopImpl knownWorkshop = workshops.requireKnown(workshop);
        return teams.create(name, knownWorkshop, members);
    }

    // ---------------------------------------------------------------- querying

    @Override
    public List<Instructor> getInstructors() {
        return instructors.getAll();
    }

    @Override
    public Instructor getInstructor(String id) {
        return instructors.get(id);
    }

    @Override
    public List<Student> getStudents() {
        return students.getAll();
    }

    @Override
    public Student getStudent(String id) {
        return students.get(id);
    }

    @Override
    public List<Workshop> getWorkshops() {
        return workshops.getAll();
    }

    @Override
    public Workshop getWorkshop(Integer id) {
        return workshops.get(id);
    }

    @Override
    public List<Team> getTeams() {
        return teams.getAll();
    }

    @Override
    public Team getTeam(Integer id) {
        return teams.get(id);
    }

    @Override
    public List<Student> getFreeStudents() {
        return students.getFree();
    }

    @Override
    public List<Student> getStudentsOfInstructor(String instructorId) {
        // An unknown id gives null here, and the team manager answers null with an empty list.
        return teams.getStudentsOfInstructor(instructors.get(instructorId));
    }

    @Override
    public List<Student> getStudentsOfWorkshop(Integer workshopId) {
        return teams.getStudentsOfWorkshop(workshops.get(workshopId));
    }

    // ---------------------------------------------------------------- files (new in API 2.0)

    @Override
    public void exportInstructorsDataToJson(File targetFileName) {
        exportManager.exportInstructors(targetFileName);
    }

    @Override
    public void exportStudentsDataToJson(File targetFileName) {
        exportManager.exportStudents(targetFileName);
    }

    @Override
    public void exportTeamsDataToJson(File targetFileName) {
        exportManager.exportTeams(targetFileName);
    }

    /** The bonus: the interface has a default implementation that throws, and here it is replaced by a real one. */
    @Override
    public List<Student> importStudentDataFromFile(File source) {
        return importManager.importStudents(source);
    }
}
