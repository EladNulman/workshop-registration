package patmal.workshops.student.impl.logic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.WorkshopSystemFactory;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bonus: importing students from a CSV file. */
class CsvImportTest {
    /** JUnit creates this folder before every test and deletes it afterwards. */
    @TempDir
    Path folder;

    private WorkshopSystem system;

    @BeforeEach
    void createEmptySystem() {
        system = WorkshopSystemFactory.create();
    }

    // ------------------------------------------------------------ valid files

    @Test
    void validFileIsImportedInFileOrder() throws IOException {
        File file = csv("id,name,email\n"
                + "s1,Alice Cohen,alice@students.edu\n"
                + "s2,Carol Dayan,carol@students.edu\n");

        List<Student> imported = system.importStudentDataFromFile(file);

        assertEquals(2, imported.size());
        assertEquals("s1", imported.get(0).getId());
        assertEquals("Alice Cohen", imported.get(0).getName());
        assertEquals("alice@students.edu", imported.get(0).getEmail());
        assertEquals("s2", imported.get(1).getId());
        // The returned objects are the registered students themselves, and they are free.
        assertSame(imported.get(0), system.getStudent("s1"));
        assertEquals(imported, system.getStudents());
        assertEquals(imported, system.getFreeStudents());
    }

    @Test
    void quotedValueWithCommaIsOneValue() throws IOException {
        File file = csv("id,name,email\n"
                + "s2,\"Friedman, Bob\",bob@students.edu\n");

        system.importStudentDataFromFile(file);

        assertEquals("Friedman, Bob", system.getStudent("s2").getName());
    }

    @Test
    void fileIsReadAsUtf8() throws IOException {
        File file = csv("id,name,email\n"
                + "s1,Zoë שלום,zoe@students.edu\n");

        system.importStudentDataFromFile(file);

        assertEquals("Zoë שלום", system.getStudent("s1").getName());
    }

    @Test
    void emptyLinesAndWindowsLineEndingsAreFine() throws IOException {
        File file = csv("id,name,email\r\n"
                + "\r\n"
                + "s1,Alice Cohen,alice@students.edu\r\n"
                + "\r\n"
                + "s2,Bob Friedman,bob@students.edu\r\n"
                + "\r\n");

        List<Student> imported = system.importStudentDataFromFile(file);

        assertEquals(2, imported.size());
        assertEquals("bob@students.edu", system.getStudent("s2").getEmail());
    }

    @Test
    void byteOrderMarkAtTheStartOfTheFileIsIgnored() throws IOException {
        // This is how Excel saves a "CSV UTF-8" file: an invisible mark comes before the header.
        File file = csv("\uFEFFid,name,email\r\n"
                + "s1,Alice Cohen,alice@students.edu\r\n");

        List<Student> imported = system.importStudentDataFromFile(file);

        assertEquals(1, imported.size());
        assertEquals("s1", imported.get(0).getId());
    }

    @Test
    void fileWithOnlyTheHeaderRegistersNothing() throws IOException {
        File file = csv("id,name,email\n");

        List<Student> imported = system.importStudentDataFromFile(file);

        assertTrue(imported.isEmpty());
        assertTrue(system.getStudents().isEmpty());
    }

    @Test
    void importedStudentsJoinTheExistingOnes() throws IOException {
        Student alice = system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        File file = csv("id,name,email\n"
                + "s2,Bob Friedman,bob@students.edu\n");

        List<Student> imported = system.importStudentDataFromFile(file);

        assertEquals(1, imported.size());
        assertEquals(2, system.getStudents().size());
        assertSame(alice, system.getStudent("s1"));
    }

    // ------------------------------------------------------------ rejected lines

    @Test
    void importStopsAtTheFirstRejectedLine() throws IOException {
        system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        File file = csv("id,name,email\n"
                + "s20,Okay One,one@students.edu\n"
                + "s1,Duplicate,dup@students.edu\n"
                + "s21,Never Reached,never@students.edu\n");

        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(file));

        assertNotNull(system.getStudent("s20"), "the line before the rejected one stays registered");
        assertNull(system.getStudent("s21"), "the lines after the rejected one are not imported");
        assertEquals("Alice Cohen", system.getStudent("s1").getName(), "the existing student did not change");
        assertEquals(2, system.getStudents().size());
    }

    @Test
    void lineWithInvalidEmailIsRejected() throws IOException {
        File file = csv("id,name,email\n"
                + "s30,Bad Mail,not-an-email\n");

        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(file));

        assertNull(system.getStudent("s30"));
    }

    @Test
    void lineWithWrongNumberOfValuesIsRejected() throws IOException {
        File tooFew = csv("id,name,email\n"
                + "s1,Alice Cohen,alice@students.edu\n"
                + "s2,Only Name\n");
        File tooMany = csv("id,name,email\n"
                + "s3,Carol Dayan,carol@students.edu,something more\n");

        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(tooFew));
        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(tooMany));

        // Only the valid line that came before the short line was registered.
        assertEquals(1, system.getStudents().size());
        assertNotNull(system.getStudent("s1"));
    }

    @Test
    void lineWithBrokenCsvSyntaxIsRejected() throws IOException {
        File textAfterClosingQuote = csv("id,name,email\n"
                + "s1,Alice Cohen,alice@students.edu\n"
                + "s2,\"Bob\"x,bob@students.edu\n"
                + "s3,Carol Dayan,carol@students.edu\n");
        File quoteThatIsNeverClosed = csv("id,name,email\n"
                + "s4,\"David Peretz,david@students.edu\n");

        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(textAfterClosingQuote));
        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(quoteThatIsNeverClosed));

        // As with any rejected line: what came before it stays, what comes after it is not imported.
        assertEquals(1, system.getStudents().size());
        assertNotNull(system.getStudent("s1"));
    }

    // ------------------------------------------------------------ the header

    @Test
    void wrongHeaderIsRejectedAndNothingIsRegistered() throws IOException {
        File otherNames = csv("a,b,c\n" + "s1,Alice Cohen,alice@students.edu\n");
        File otherOrder = csv("name,id,email\n" + "Alice Cohen,s1,alice@students.edu\n");
        File otherCase = csv("ID,Name,Email\n" + "s1,Alice Cohen,alice@students.edu\n");
        File noHeader = csv("s1,Alice Cohen,alice@students.edu\n");

        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(otherNames));
        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(otherOrder));
        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(otherCase));
        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(noHeader));

        assertTrue(system.getStudents().isEmpty());
    }

    @Test
    void emptyFileIsRejected() throws IOException {
        File file = csv("");

        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(file));
    }

    // ------------------------------------------------------------ the file itself

    @Test
    void missingFileGivesUncheckedIOException() {
        File file = folder.resolve("no-such-file.csv").toFile();

        assertThrows(UncheckedIOException.class, () -> system.importStudentDataFromFile(file));
    }

    @Test
    void fileThatIsNotUtf8GivesUncheckedIOException() throws IOException {
        // The byte 0xEB is "e with two dots" in the old Latin-1 encoding, and is not valid UTF-8.
        Path path = Files.createTempFile(folder, "students", ".csv");
        Files.write(path, "id,name,email\ns1,Zo\u00eb,zoe@students.edu\n".getBytes(StandardCharsets.ISO_8859_1));

        assertThrows(UncheckedIOException.class, () -> system.importStudentDataFromFile(path.toFile()));

        assertTrue(system.getStudents().isEmpty());
    }

    @Test
    void nullFileIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> system.importStudentDataFromFile(null));
    }

    // ------------------------------------------------------------ helper

    /** Writes the text to a new CSV file in the temporary folder, in UTF-8. */
    private File csv(String content) throws IOException {
        Path path = Files.createTempFile(folder, "students", ".csv");
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path.toFile();
    }
}
