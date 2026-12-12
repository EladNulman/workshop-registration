package patmal.workshops.student.impl.logic;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Person;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/**
 * The export manager: writes the data of the system to JSON files, with the Jackson library.
 * <p>
 * How it works: for every export we build a tree of JSON nodes ourselves - an {@link ObjectNode} is a JSON
 * object {@code { }} and an {@link ArrayNode} is a JSON array {@code [ ]} - and Jackson turns the tree into text.
 * <p>
 * Why build the tree ourselves? Our objects point at each other in circles (a student knows its team, and the team
 * knows its students). Handing them to the library as they are does not work: it follows the circle deeper and
 * deeper until it gives up with an error. Here every method writes exactly the fields of the required format
 * and only goes "down" the tree, so a cycle cannot happen.
 * <p>
 * An export only reads from the managers - it never changes the system.
 */
@Component
final class ExportManager {
    private static final Logger LOGGER = LogManager.getLogger(ExportManager.class);

    /** The main object of Jackson: it creates the nodes and writes them to a file. */
    private final ObjectMapper mapper = new ObjectMapper();
    private final InstructorManager instructors;
    private final StudentManager students;
    private final TeamManager teams;

    /** The container passes in the three manager beans that the exports read from. */
    @Autowired
    ExportManager(InstructorManager instructors, StudentManager students, TeamManager teams) {
        this.instructors = instructors;
        this.students = students;
        this.teams = teams;
    }

    // ---------------------------------------------------------------- the three exports

    /** instructor -> its workshops -> the teams of each workshop -> the students of each team. */
    void exportInstructors(File target) {
        ArrayNode instructorsNode = mapper.createArrayNode();
        for (Instructor instructor : instructors.getAll()) {
            ObjectNode instructorNode = personNode(instructor);
            ArrayNode workshopsNode = instructorNode.putArray("workshops"); // stays [] without workshops
            for (Workshop workshop : instructor.getWorkshops()) {
                ObjectNode workshopNode = workshopNode(workshop);
                ArrayNode teamsNode = workshopNode.putArray("teams"); // stays [] without teams
                for (Team team : teams.getTeamsOfWorkshop(workshop)) {
                    ObjectNode teamNode = teamNode(team);
                    teamNode.set("students", studentsNode(team));
                    teamsNode.add(teamNode);
                }
                workshopsNode.add(workshopNode);
            }
            instructorsNode.add(instructorNode);
        }
        write(instructorsNode, target, "instructors");
    }

    /** student -> its team (with the ids of all its students) -> the workshop of the team -> its instructor. */
    void exportStudents(File target) {
        Map<String, Team> teamByStudentId = teamByStudentId();
        ArrayNode studentsNode = mapper.createArrayNode();
        for (Student student : students.getAll()) {
            ObjectNode studentNode = personNode(student);
            Team team = teamByStudentId.get(student.getId());
            if (team == null) {
                studentNode.putNull("team"); // a free student
            } else {
                ObjectNode teamNode = teamNode(team);
                // Only the ids of the members: writing the full students here would bring us back to where we started.
                ArrayNode studentIdsNode = teamNode.putArray("studentIds");
                for (Student member : team.getStudents()) {
                    studentIdsNode.add(member.getId());
                }
                teamNode.set("workshop", workshopWithInstructorNode(team.getWorkshop()));
                studentNode.set("team", teamNode);
            }
            studentsNode.add(studentNode);
        }
        write(studentsNode, target, "students");
    }

    /** team -> its students, and the workshop of the team -> its instructor. */
    void exportTeams(File target) {
        ArrayNode teamsNode = mapper.createArrayNode();
        for (Team team : teams.getAll()) {
            ObjectNode teamNode = teamNode(team);
            teamNode.set("students", studentsNode(team));
            teamNode.set("workshop", workshopWithInstructorNode(team.getWorkshop()));
            teamsNode.add(teamNode);
        }
        write(teamsNode, target, "teams");
    }

    // ---------------------------------------------------------------- the building blocks

    /** The details of a person (an instructor or a student) are exactly: id, name, email. */
    private ObjectNode personNode(Person person) {
        ObjectNode node = mapper.createObjectNode();
        node.put("id", person.getId());
        node.put("name", person.getName());
        node.put("email", person.getEmail());
        return node;
    }

    /** The details of a workshop: id (a number), name, description. */
    private ObjectNode workshopNode(Workshop workshop) {
        ObjectNode node = mapper.createObjectNode();
        node.put("id", workshop.getId());
        node.put("name", workshop.getName());
        node.put("description", workshop.getDescription());
        return node;
    }

    /** A workshop and below it its instructor - or the JSON value null when it has none. */
    private ObjectNode workshopWithInstructorNode(Workshop workshop) {
        ObjectNode node = workshopNode(workshop);
        Instructor instructor = workshop.getInstructor();
        if (instructor == null) {
            node.putNull("instructor");
        } else {
            node.set("instructor", personNode(instructor));
        }
        return node;
    }

    /** The start of every team object: id (a number) and name. Each export adds what it needs below it. */
    private ObjectNode teamNode(Team team) {
        ObjectNode node = mapper.createObjectNode();
        node.put("id", team.getId());
        node.put("name", team.getName());
        return node;
    }

    /** The students of a team, each one with its own details only (never with its team again). */
    private ArrayNode studentsNode(Team team) {
        ArrayNode node = mapper.createArrayNode();
        for (Student student : team.getStudents()) {
            node.add(personNode(student));
        }
        return node;
    }

    /**
     * Student id -> the team of that student. The Student interface cannot tell us the team itself
     * (only its name), so we go over the teams once and note the team of every member.
     * A free student is simply not in the map.
     */
    private Map<String, Team> teamByStudentId() {
        Map<String, Team> teamByStudentId = new HashMap<>();
        for (Team team : teams.getAll()) {
            for (Student member : team.getStudents()) {
                teamByStudentId.put(member.getId(), team);
            }
        }
        return teamByStudentId;
    }

    // ---------------------------------------------------------------- writing the file

    /**
     * Writes the array to the file. Jackson writes UTF-8, creates the file when it is missing and replaces
     * the old content when it exists.
     *
     * @param what the kind of the exported objects, for the log line
     */
    private void write(ArrayNode content, File target, String what) {
        Validation.requireNonNull(target, "target file");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(target, content);
        } catch (IOException e) {
            // For example: the folder of the file does not exist. The API has no checked exception,
            // so the IOException is wrapped in the unchecked one that the exercise asks for.
            throw new UncheckedIOException("Cannot write the file " + target, e);
        }
        LOGGER.info("Exported {} {} to {}", content.size(), what, target.getAbsolutePath());
    }
}
