package patmal.workshops.student.impl.logic;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In-memory implementation of {@link WorkshopSystem}.
 * <p>
 * Design decisions:
 * <ul>
 *   <li>Invalid operations throw {@link IllegalArgumentException}. Every request is fully validated before anything
 *       is changed, and ids are only taken after validation, so a rejected operation leaves the system untouched
 *       and does not consume an id.</li>
 *   <li>Lookup of an unknown key returns {@code null} for {@code getX(id)} and an empty list for
 *       {@code getStudentsOfX(id)} - never an exception.</li>
 *   <li>Returned lists are always new copies, never {@code null}.</li>
 * </ul>
 */
public class WorkshopSystemImpl implements WorkshopSystem {
    private final Map<String, InstructorImpl> instructors = new LinkedHashMap<>();
    private final Map<String, StudentImpl> students = new LinkedHashMap<>();
    private final Map<Integer, WorkshopImpl> workshops = new LinkedHashMap<>();
    private final Map<Integer, TeamImpl> teams = new LinkedHashMap<>();
    private int nextWorkshopId = 1;
    private int nextTeamId = 1;

    public WorkshopSystemImpl() {
    }

    // ---------------------------------------------------------------- creating

    @Override
    public Instructor createInstructor(String id, String name, String email) {
        requireNonNull(id, "instructor id");
        if (instructors.containsKey(id)) {
            throw new IllegalArgumentException("Instructor already exists: " + id);
        }
        InstructorImpl instructor = new InstructorImpl(id, name, email);
        instructors.put(id, instructor);
        return instructor;
    }

    @Override
    public Student createStudent(String id, String name, String email) {
        requireNonNull(id, "student id");
        if (students.containsKey(id)) {
            throw new IllegalArgumentException("Student already exists: " + id);
        }
        StudentImpl student = new StudentImpl(id, name, email);
        students.put(id, student);
        return student;
    }

    @Override
    public Workshop createWorkshop(String name, String description) {
        WorkshopImpl workshop = new WorkshopImpl(nextWorkshopId++, name, description);
        workshops.put(workshop.getId(), workshop);
        return workshop;
    }

    @Override
    public void associateWorkshopWithInstructor(Instructor instructor, Workshop workshop) {
        InstructorImpl knownInstructor = requireKnownInstructor(instructor);
        WorkshopImpl knownWorkshop = requireKnownWorkshop(workshop);
        knownWorkshop.setInstructor(knownInstructor);
    }

    @Override
    public Team createTeam(String name, Workshop workshop, List<String> members) {
        WorkshopImpl knownWorkshop = requireKnownWorkshop(workshop);
        requireNonNull(members, "team members");
        if (members.isEmpty()) {
            throw new IllegalArgumentException("A team must have at least one member");
        }

        // validate all the members before touching anything
        List<StudentImpl> teamStudents = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String studentId : members) {
            if (!seen.add(studentId)) {
                throw new IllegalArgumentException("Student listed twice in the team: " + studentId);
            }
            StudentImpl student = students.get(studentId);
            if (student == null) {
                throw new IllegalArgumentException("Unknown student: " + studentId);
            }
            if (!student.isFree()) {
                throw new IllegalArgumentException("Student is already in a team: " + studentId);
            }
            teamStudents.add(student);
        }

        // everything is valid - now it is safe to take an id and apply the change
        TeamImpl team = new TeamImpl(nextTeamId++, name, knownWorkshop, teamStudents);
        teams.put(team.getId(), team);
        return team;
    }

    // ---------------------------------------------------------------- querying

    @Override
    public List<Instructor> getInstructors() {
        return new ArrayList<>(instructors.values());
    }

    @Override
    public Instructor getInstructor(String id) {
        return instructors.get(id);
    }

    @Override
    public List<Student> getStudents() {
        return new ArrayList<>(students.values());
    }

    @Override
    public Student getStudent(String id) {
        return students.get(id);
    }

    @Override
    public List<Workshop> getWorkshops() {
        return new ArrayList<>(workshops.values());
    }

    @Override
    public Workshop getWorkshop(Integer id) {
        return workshops.get(id);
    }

    @Override
    public List<Team> getTeams() {
        return new ArrayList<>(teams.values());
    }

    @Override
    public Team getTeam(Integer id) {
        return teams.get(id);
    }

    @Override
    public List<Student> getFreeStudents() {
        List<Student> free = new ArrayList<>();
        for (StudentImpl student : students.values()) {
            if (student.isFree()) {
                free.add(student);
            }
        }
        return free;
    }

    @Override
    public List<Student> getStudentsOfInstructor(String instructorId) {
        InstructorImpl instructor = instructors.get(instructorId);
        List<Student> result = new ArrayList<>();
        if (instructor == null) {
            return result;
        }
        for (TeamImpl team : teams.values()) {
            if (team.getWorkshop().getInstructor() == instructor) {
                result.addAll(team.getStudents());
            }
        }
        return result;
    }

    @Override
    public List<Student> getStudentsOfWorkshop(Integer workshopId) {
        WorkshopImpl workshop = workshops.get(workshopId);
        List<Student> result = new ArrayList<>();
        if (workshop == null) {
            return result;
        }
        for (TeamImpl team : teams.values()) {
            if (team.getWorkshop() == workshop) {
                result.addAll(team.getStudents());
            }
        }
        return result;
    }

    // ---------------------------------------------------------------- exporting (new in API 2.0)

    @Override
    public void exportInstructorsDataToJson(File targetFileName) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public void exportStudentsDataToJson(File targetFileName) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public void exportTeamsDataToJson(File targetFileName) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---------------------------------------------------------------- helpers

    private static void requireNonNull(Object value, String what) {
        if (value == null) {
            throw new IllegalArgumentException(what + " must not be null");
        }
    }

    /** The given object must be one that was created by (and is still registered in) this system. */
    private InstructorImpl requireKnownInstructor(Instructor instructor) {
        requireNonNull(instructor, "instructor");
        InstructorImpl known = instructors.get(instructor.getId());
        if (known != instructor) {
            throw new IllegalArgumentException("Instructor does not belong to this system: " + instructor.getId());
        }
        return known;
    }

    private WorkshopImpl requireKnownWorkshop(Workshop workshop) {
        requireNonNull(workshop, "workshop");
        WorkshopImpl known = workshops.get(workshop.getId());
        if (known != workshop) {
            throw new IllegalArgumentException("Workshop does not belong to this system: " + workshop.getId());
        }
        return known;
    }
}
