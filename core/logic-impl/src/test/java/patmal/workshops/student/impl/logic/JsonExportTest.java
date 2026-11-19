package patmal.workshops.student.impl.logic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Workshop;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The three JSON exports. Every test exports to a temporary folder, reads the file back with Jackson
 * and checks the structure: the exact field names, the nesting and the null values.
 */
class JsonExportTest {
    /** JUnit creates this folder before every test and deletes it afterwards. */
    @TempDir
    Path folder;

    private WorkshopSystem system;

    /**
     * The data of the tests:
     * <pre>
     * i1 Dana  : workshop 1 Java (team 1 Alpha: s1, s2), workshop 2 Web (no teams)
     * i2 Yossi : no workshops
     * workshop 3 Databases: no instructor (team 2 Beta: s3)
     * s4: free
     * </pre>
     */
    @BeforeEach
    void createSystemWithData() {
        system = new WorkshopSystemImpl();
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana.levi@univ.edu");
        system.createInstructor("i2", "Yossi Mizrahi", "yossi.mizrahi@univ.edu");
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        Workshop web = system.createWorkshop("Web Workshop", "HTML and friends");
        Workshop databases = system.createWorkshop("Databases", "SQL");
        system.associateWorkshopWithInstructor(dana, java);
        system.associateWorkshopWithInstructor(dana, web);
        system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        system.createStudent("s2", "Bob Friedman", "bob@students.edu");
        system.createStudent("s3", "Carol Dayan", "carol@students.edu");
        system.createStudent("s4", "David Peretz", "david@students.edu");
        system.createTeam("Alpha", java, List.of("s1", "s2"));
        system.createTeam("Beta", databases, List.of("s3"));
    }

    // ------------------------------------------------------------ instructors

    @Test
    void instructorsExportDrillsDownToTheStudents() throws IOException {
        File file = folder.resolve("instructors.json").toFile();

        system.exportInstructorsDataToJson(file);

        JsonNode instructors = readJson(file);
        assertTrue(instructors.isArray());
        assertEquals(2, instructors.size());

        JsonNode dana = instructors.get(0);
        assertEquals(List.of("id", "name", "email", "workshops"), fieldNames(dana));
        assertEquals("i1", dana.get("id").asText());
        assertEquals("Dana Levi", dana.get("name").asText());
        assertEquals("dana.levi@univ.edu", dana.get("email").asText());
        assertEquals(2, dana.get("workshops").size());

        JsonNode java = dana.get("workshops").get(0);
        assertEquals(List.of("id", "name", "description", "teams"), fieldNames(java));
        assertTrue(java.get("id").isInt(), "a workshop id is a number, not text");
        assertEquals(1, java.get("id").asInt());
        assertEquals("Java Workshop", java.get("name").asText());
        assertEquals("OOP with Java", java.get("description").asText());
        assertEquals(1, java.get("teams").size());

        JsonNode alpha = java.get("teams").get(0);
        assertEquals(List.of("id", "name", "students"), fieldNames(alpha));
        assertTrue(alpha.get("id").isInt(), "a team id is a number, not text");
        assertEquals("Alpha", alpha.get("name").asText());
        assertEquals(2, alpha.get("students").size());

        // The students inside a team have their own details only - no way back to the team (no cycle).
        JsonNode alice = alpha.get("students").get(0);
        assertEquals(List.of("id", "name", "email"), fieldNames(alice));
        assertEquals("s1", alice.get("id").asText());
    }

    @Test
    void instructorsExportWritesEmptyArraysWhenThereIsNothingBelow() throws IOException {
        File file = folder.resolve("instructors.json").toFile();

        system.exportInstructorsDataToJson(file);

        JsonNode instructors = readJson(file);
        JsonNode webWorkshop = instructors.get(0).get("workshops").get(1);
        JsonNode yossi = instructors.get(1);
        assertTrue(webWorkshop.get("teams").isArray());
        assertEquals(0, webWorkshop.get("teams").size(), "a workshop without teams");
        assertTrue(yossi.get("workshops").isArray());
        assertEquals(0, yossi.get("workshops").size(), "an instructor without workshops");
    }

    // ------------------------------------------------------------ students

    @Test
    void studentsExportDrillsDownToTheInstructor() throws IOException {
        File file = folder.resolve("students.json").toFile();

        system.exportStudentsDataToJson(file);

        JsonNode students = readJson(file);
        assertEquals(4, students.size(), "every student is exported, free or not");

        JsonNode alice = students.get(0);
        assertEquals(List.of("id", "name", "email", "team"), fieldNames(alice));
        assertEquals("s1", alice.get("id").asText());

        JsonNode team = alice.get("team");
        assertEquals(List.of("id", "name", "studentIds", "workshop"), fieldNames(team));
        assertEquals(1, team.get("id").asInt());
        assertEquals("Alpha", team.get("name").asText());
        // The ids of all the students of the team, including the student itself.
        assertEquals(2, team.get("studentIds").size());
        assertEquals("s1", team.get("studentIds").get(0).asText());
        assertEquals("s2", team.get("studentIds").get(1).asText());

        JsonNode workshop = team.get("workshop");
        assertEquals(List.of("id", "name", "description", "instructor"), fieldNames(workshop));
        assertEquals(1, workshop.get("id").asInt());

        JsonNode instructor = workshop.get("instructor");
        assertEquals(List.of("id", "name", "email"), fieldNames(instructor));
        assertEquals("i1", instructor.get("id").asText());
    }

    @Test
    void missingRelationsAreWrittenAsNull() throws IOException {
        File file = folder.resolve("students.json").toFile();

        system.exportStudentsDataToJson(file);

        JsonNode students = readJson(file);
        // s3 is in team Beta, whose workshop has no instructor.
        JsonNode carolWorkshop = students.get(2).get("team").get("workshop");
        assertTrue(carolWorkshop.has("instructor"), "the field exists...");
        assertTrue(carolWorkshop.get("instructor").isNull(), "...and its value is null");
        // s4 is a free student.
        JsonNode david = students.get(3);
        assertEquals(List.of("id", "name", "email", "team"), fieldNames(david));
        assertTrue(david.get("team").isNull());
    }

    // ------------------------------------------------------------ teams

    @Test
    void teamsExportHasStudentsWorkshopAndInstructor() throws IOException {
        File file = folder.resolve("teams.json").toFile();

        system.exportTeamsDataToJson(file);

        JsonNode teams = readJson(file);
        assertEquals(2, teams.size());

        JsonNode alpha = teams.get(0);
        assertEquals(List.of("id", "name", "students", "workshop"), fieldNames(alpha));
        assertTrue(alpha.get("id").isInt());
        assertEquals("Alpha", alpha.get("name").asText());
        assertEquals(2, alpha.get("students").size());
        assertEquals(List.of("id", "name", "email"), fieldNames(alpha.get("students").get(1)));
        assertEquals("s2", alpha.get("students").get(1).get("id").asText());
        assertEquals(List.of("id", "name", "description", "instructor"), fieldNames(alpha.get("workshop")));
        assertEquals("i1", alpha.get("workshop").get("instructor").get("id").asText());

        JsonNode beta = teams.get(1);
        assertEquals("Beta", beta.get("name").asText());
        assertEquals(3, beta.get("workshop").get("id").asInt());
        assertTrue(beta.get("workshop").get("instructor").isNull());
    }

    // ------------------------------------------------------------ files

    @Test
    void emptySystemExportsEmptyArrays() throws IOException {
        WorkshopSystem emptySystem = new WorkshopSystemImpl();
        File instructors = folder.resolve("i.json").toFile();
        File students = folder.resolve("s.json").toFile();
        File teams = folder.resolve("t.json").toFile();

        emptySystem.exportInstructorsDataToJson(instructors);
        emptySystem.exportStudentsDataToJson(students);
        emptySystem.exportTeamsDataToJson(teams);

        for (File file : List.of(instructors, students, teams)) {
            JsonNode json = readJson(file);
            assertTrue(json.isArray());
            assertEquals(0, json.size());
        }
    }

    @Test
    void existingFileIsCompletelyOverwritten() throws IOException {
        Path path = folder.resolve("teams.json");
        // An old file that is much longer than the new content, and is not JSON at all.
        Files.writeString(path, "old content, ".repeat(2000), StandardCharsets.UTF_8);

        system.exportTeamsDataToJson(path.toFile());

        // If anything of the old content were left, reading the file as JSON would fail.
        assertEquals(2, readJson(path.toFile()).size());
    }

    @Test
    void fileInMissingFolderGivesUncheckedIOException() {
        File file = folder.resolve("no-such-folder").resolve("teams.json").toFile();

        assertThrows(UncheckedIOException.class, () -> system.exportInstructorsDataToJson(file));
        assertThrows(UncheckedIOException.class, () -> system.exportStudentsDataToJson(file));
        assertThrows(UncheckedIOException.class, () -> system.exportTeamsDataToJson(file));
    }

    @Test
    void nullFileIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> system.exportInstructorsDataToJson(null));
        assertThrows(IllegalArgumentException.class, () -> system.exportStudentsDataToJson(null));
        assertThrows(IllegalArgumentException.class, () -> system.exportTeamsDataToJson(null));
    }

    @Test
    void nonAsciiTextIsWrittenInUtf8() throws IOException {
        system.createStudent("s5", "Zoë שלום", "zoe@students.edu");
        Path path = folder.resolve("students.json");

        system.exportStudentsDataToJson(path.toFile());

        // Reading the bytes explicitly as UTF-8 must give back the same characters.
        String text = Files.readString(path, StandardCharsets.UTF_8);
        assertTrue(text.contains("Zoë שלום"));
        assertEquals("Zoë שלום", readJson(path.toFile()).get(4).get("name").asText());
    }

    @Test
    void exportDoesNotChangeTheSystem() {
        system.exportInstructorsDataToJson(folder.resolve("i.json").toFile());
        system.exportStudentsDataToJson(folder.resolve("s.json").toFile());
        system.exportTeamsDataToJson(folder.resolve("t.json").toFile());

        assertEquals(2, system.getInstructors().size());
        assertEquals(3, system.getWorkshops().size());
        assertEquals(4, system.getStudents().size());
        assertEquals(2, system.getTeams().size());
        assertEquals(1, system.getFreeStudents().size());
    }

    @Test
    void secondExportShowsTheChangesMadeAfterTheFirst() throws IOException {
        File file = folder.resolve("teams.json").toFile();
        system.exportTeamsDataToJson(file);

        system.createTeam("Gamma", system.getWorkshop(2), List.of("s4"));
        system.exportTeamsDataToJson(file);

        JsonNode teams = readJson(file);
        assertEquals(3, teams.size());
        assertEquals("Gamma", teams.get(2).get("name").asText());
    }

    // ------------------------------------------------------------ helpers

    /** Reads the whole file as a JSON tree. Fails when the file is not valid JSON. */
    private static JsonNode readJson(File file) throws IOException {
        return new ObjectMapper().readTree(file);
    }

    /** The names of the fields of a JSON object, in the order they appear in the file. */
    private static List<String> fieldNames(JsonNode object) {
        List<String> names = new ArrayList<>();
        object.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
