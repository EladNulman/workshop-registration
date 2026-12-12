package patmal.workshops.student.impl.logic;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Workshop;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The settings of application.properties must make sense, or the container does not start.
 * <p>
 * A test changes a setting with a Java system property: in the environment of the container it wins over
 * the file (exactly like {@code java -Dteam.max-students=2 -jar ...}). The property is removed at the end of the test.
 */
class TeamSettingsTest {

    @Test
    void minimumLargerThanMaximumStopsTheContainer() {
        assertContainerDoesNotStart("team.min-students", "4", "team.max-students (3) is smaller than team.min-students (4)");
    }

    @Test
    void minimumOfZeroStopsTheContainer() {
        assertContainerDoesNotStart("team.min-students", "0", "team.min-students is 0");
    }

    @Test
    void instructorLimitBelowTheTeamSizeStopsTheContainer() {
        assertContainerDoesNotStart("instructor.max-students", "2", "instructor.max-students (2) is smaller than team.max-students (3)");
    }

    @Test
    void valueThatIsNotANumberStopsTheContainer() {
        // The container cannot turn "three" into an int, so it fails before checkSettings is even called.
        System.setProperty("team.max-students", "three");
        try {
            assertThrows(BeanCreationException.class, () -> new AnnotationConfigApplicationContext(WorkshopSystemConfig.class));
        } finally {
            System.clearProperty("team.max-students");
        }
    }

    /** Bonus: a system property changes a setting without touching any file. */
    @Test
    void systemPropertyWinsOverTheFile() {
        System.setProperty("team.max-students", "2");
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(WorkshopSystemConfig.class)) {
            WorkshopSystem system = context.getBean(WorkshopSystem.class);
            Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
            system.associateWorkshopWithInstructor(system.createInstructor("i1", "Dana Levi", "dana@univ.edu"), java);
            system.createStudent("s1", "Alice Cohen", "alice@students.edu");
            system.createStudent("s2", "Bob Friedman", "bob@students.edu");
            system.createStudent("s3", "Carol Dayan", "carol@students.edu");

            // The file says 3, the system property says 2 - and the system property wins.
            assertThrows(IllegalArgumentException.class, () -> system.createTeam("Alpha", java, List.of("s1", "s2", "s3")));
            assertEquals(2, system.createTeam("Alpha", java, List.of("s1", "s2")).getStudents().size());
        } finally {
            System.clearProperty("team.max-students");
        }
    }

    /** Starts a container with one setting changed, and expects checkSettings to stop it with this message. */
    private static void assertContainerDoesNotStart(String key, String value, String expectedMessage) {
        System.setProperty(key, value);
        try {
            BeanCreationException e = assertThrows(BeanCreationException.class,
                    () -> new AnnotationConfigApplicationContext(WorkshopSystemConfig.class));
            // The container wraps the exception of checkSettings; the original one is the "most specific cause".
            Throwable cause = e.getMostSpecificCause();
            assertInstanceOf(IllegalStateException.class, cause);
            assertTrue(cause.getMessage().contains(expectedMessage), cause.getMessage());
        } finally {
            System.clearProperty(key);
        }
    }
}
