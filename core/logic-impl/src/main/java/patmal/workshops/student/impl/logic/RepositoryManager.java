package patmal.workshops.student.impl.logic;

import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.List;

/**
 * The storage of the system: the only place where the data is kept and found.
 * <p>
 * The managers hold the rules and keep no data of their own. They decide what to store, and this interface
 * only stores it and finds it again. It also hands out the ids of the workshops and the teams.
 * <p>
 * The managers know only this interface, not the class behind it. Today the class behind it keeps the data
 * in memory ({@link InMemoryRepositoryManager}); in the next exercises it is replaced by a database, and the
 * managers do not need to change.
 * <p>
 * The rules of every method: a missing key gives {@code null}, and a returned list is a new list in the order
 * in which the objects were saved.
 */
interface RepositoryManager {

    // ---------------------------------------------------------------- instructors

    void saveInstructor(InstructorImpl instructor);

    InstructorImpl findInstructor(String id);

    List<InstructorImpl> findAllInstructors();

    // ---------------------------------------------------------------- students

    void saveStudent(StudentImpl student);

    StudentImpl findStudent(String id);

    List<StudentImpl> findAllStudents();

    // ---------------------------------------------------------------- workshops

    /**
     * Hands out the id of a new workshop. The manager asks for it only after the request was found valid,
     * so a rejected request never uses up an id.
     */
    int nextWorkshopId();

    void saveWorkshop(WorkshopImpl workshop);

    WorkshopImpl findWorkshop(Integer id);

    List<WorkshopImpl> findAllWorkshops();

    /** Only removes the object; what else must happen (the cascade) is a rule, and is done by the manager. */
    void deleteWorkshop(Integer id);

    // ---------------------------------------------------------------- teams

    /** Hands out the id of a new team, like {@link #nextWorkshopId()}. */
    int nextTeamId();

    void saveTeam(TeamImpl team);

    TeamImpl findTeam(Integer id);

    List<TeamImpl> findAllTeams();

    /** Only removes the object, like {@link #deleteWorkshop}. */
    void deleteTeam(Integer id);
}
