package patmal.workshops.student.impl.logic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.WorkshopSystemFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The operations that API 3.0 added, and the kinds of the failures. */
class PreferencesAndDeletingTest {
    private WorkshopSystem system;
    private Instructor dana;
    private Workshop java;
    private Workshop web;
    private Student alice;
    private Student bob;

    /** Dana teaches Java (1) and Web (2). Alice (s1) is in team Alpha (1) of Java, Bob (s2) in team Beta (2) of Web. */
    @BeforeEach
    void createSystem() {
        system = WorkshopSystemFactory.create();
        dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        java = system.createWorkshop("Java Workshop", "OOP with Java");
        web = system.createWorkshop("Web Workshop", null);
        system.associateWorkshopWithInstructor(dana, java);
        system.associateWorkshopWithInstructor(dana, web);
        alice = system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        bob = system.createStudent("s2", "Bob Friedman", "bob@students.edu");
        system.createTeam("Alpha", java, List.of("s1"));
        system.createTeam("Beta", web, List.of("s2"));
    }

    // ------------------------------------------------------------ preferences

    @Test
    void preferencesAreSeenFromBothSidesAndAreReplacedAsAWhole() {
        assertTrue(alice.getPreferredWorkshopIds().isEmpty());

        system.updateStudentPreferences("s1", List.of(1, 2));
        system.updateStudentPreferences("s2", List.of(2));
        assertEquals(List.of(1, 2), alice.getPreferredWorkshopIds());
        assertEquals(List.of(alice, bob), system.getStudentsInterestedInWorkshop(2));

        system.updateStudentPreferences("s1", List.of(1));
        assertEquals(List.of(bob), system.getStudentsInterestedInWorkshop(2));

        system.updateStudentPreferences("s1", List.of());
        assertTrue(system.getStudentsInterestedInWorkshop(1).isEmpty());
    }

    @Test
    void rejectedPreferencesChangeNothing() {
        system.updateStudentPreferences("s1", List.of(1));

        assertThrows(InvalidRequestException.class, () -> system.updateStudentPreferences("s1", List.of(2, 2)));
        assertThrows(InvalidRequestException.class, () -> system.updateStudentPreferences("s1", null));
        assertThrows(NotFoundException.class, () -> system.updateStudentPreferences("s1", List.of(2, 99)));
        assertThrows(NotFoundException.class, () -> system.updateStudentPreferences("nobody", List.of(2)));

        assertEquals(List.of(1), alice.getPreferredWorkshopIds());
    }

    // ------------------------------------------------------------ deleting

    @Test
    void deletingATeamFreesItsStudentsAndItsIdIsNotUsedAgain() {
        system.deleteTeam(2);

        assertNull(system.getTeam(2));
        assertNull(bob.getTeamName());
        assertEquals(List.of(bob), system.getFreeStudents());
        assertEquals(List.of(alice), system.getStudentsOfInstructor("i1"));
        assertEquals(3, system.createTeam("Gamma", web, List.of("s2")).getId());
        assertThrows(NotFoundException.class, () -> system.deleteTeam(2));
    }

    @Test
    void deletingAWorkshopDeletesWhatDependsOnIt() {
        system.updateStudentPreferences("s2", List.of(1, 2));

        system.deleteWorkshop(1);

        assertNull(system.getWorkshop(1));
        assertNull(system.getTeam(1));
        assertEquals(List.of(alice), system.getFreeStudents());
        assertEquals(List.of(web), dana.getWorkshops());
        assertEquals(List.of(2), bob.getPreferredWorkshopIds());
        assertEquals("Beta", bob.getTeamName(), "the team of the other workshop stays");
        assertEquals(3, system.createWorkshop("New", null).getId());
        assertThrows(NotFoundException.class, () -> system.deleteWorkshop(1));
    }

    @Test
    void aDeletedWorkshopIsUnknownAlsoToWhoeverStillHoldsTheObject() {
        system.deleteWorkshop(1);

        assertThrows(NotFoundException.class, () -> system.createTeam("Late", java, List.of("s1")));
        assertThrows(NotFoundException.class, () -> system.associateWorkshopWithInstructor(dana, java));
    }

    // ------------------------------------------------------------ the kinds of the failures

    @Test
    void everyFailureTellsItsKind() {
        system.createStudent("s3", "Carol Dayan", "carol@students.edu");
        Workshop mobile = system.createWorkshop("Mobile Apps", null);

        assertThrows(InvalidRequestException.class, () -> system.createStudent("bad id", "Zed", "z@univ.edu"));
        assertThrows(InvalidRequestException.class, () -> system.createStudent("s9", " ", "z@univ.edu"));
        assertThrows(InvalidRequestException.class, () -> system.createStudent("s9", "Zed", "not-an-email"));
        assertThrows(InvalidRequestException.class, () -> system.createTeam("T", java, List.of("s3", "s3")));
        assertThrows(NotFoundException.class, () -> system.createTeam("T", java, List.of("nobody")));
        assertThrows(ConflictException.class, () -> system.createStudent("s1", "Zed", "z@univ.edu"));
        assertThrows(ConflictException.class, () -> system.createTeam("T", java, List.of("s3", "s1")));
        assertThrows(RuleViolationException.class, () -> system.createTeam("T", java, List.of()));
        assertThrows(RuleViolationException.class, () -> system.createTeam("T", mobile, List.of("s3")));
    }
}
