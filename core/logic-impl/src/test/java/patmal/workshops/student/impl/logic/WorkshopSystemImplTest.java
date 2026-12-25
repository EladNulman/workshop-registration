package patmal.workshops.student.impl.logic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.WorkshopSystemFactory;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rules of the registration system itself (the behavior that already existed in EX1):
 * creating, the rejected operations, and the queries.
 */
class WorkshopSystemImplTest {
    private WorkshopSystem system;

    /** Every test starts with a new, empty system, taken from the bridge - like the tester does. */
    @BeforeEach
    void createEmptySystem() {
        system = WorkshopSystemFactory.create();
    }

    // ------------------------------------------------------------ instructors and students

    @Test
    void createdInstructorIsRegistered() {
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");

        assertEquals("i1", dana.getId());
        assertEquals("Dana Levi", dana.getName());
        assertEquals("dana@univ.edu", dana.getEmail());
        assertTrue(dana.getWorkshops().isEmpty());
        assertSame(dana, system.getInstructor("i1"));
        assertEquals(List.of(dana), system.getInstructors());
    }

    @Test
    void createdStudentIsRegisteredAndFree() {
        Student alice = system.createStudent("s1", "Alice Cohen", "alice@students.edu");

        assertSame(alice, system.getStudent("s1"));
        assertEquals(List.of(alice), system.getStudents());
        assertEquals(List.of(alice), system.getFreeStudents());
        assertNull(alice.getTeamName());
    }

    @Test
    void duplicateIdIsRejectedAndTheFirstOneStays() {
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        Student alice = system.createStudent("s1", "Alice Cohen", "alice@students.edu");

        assertThrows(IllegalArgumentException.class,
                () -> system.createInstructor("i1", "Somebody Else", "other@univ.edu"));
        assertThrows(IllegalArgumentException.class,
                () -> system.createStudent("s1", "Somebody Else", "other@students.edu"));

        assertSame(dana, system.getInstructor("i1"));
        assertSame(alice, system.getStudent("s1"));
        assertEquals(1, system.getInstructors().size());
        assertEquals(1, system.getStudents().size());
    }

    @Test
    void instructorAndStudentMayHaveTheSameId() {
        // They are two separate collections, so the same id in both is not a duplicate.
        system.createInstructor("x1", "Dana Levi", "dana@univ.edu");
        system.createStudent("x1", "Alice Cohen", "alice@students.edu");

        assertEquals(1, system.getInstructors().size());
        assertEquals(1, system.getStudents().size());
    }

    @Test
    void nullIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> system.createInstructor(null, "Dana Levi", "dana@univ.edu"));
        assertThrows(IllegalArgumentException.class, () -> system.createStudent(null, "Alice Cohen", "alice@students.edu"));

        assertTrue(system.getInstructors().isEmpty());
        assertTrue(system.getStudents().isEmpty());
    }

    // ------------------------------------------------------------ workshops

    @Test
    void workshopIdsStartAtOneAndGrow() {
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        Workshop web = system.createWorkshop("Web Workshop", "HTML and friends");

        assertEquals(1, java.getId());
        assertEquals(2, web.getId());
        assertNull(java.getInstructor());
        assertSame(web, system.getWorkshop(2));
        assertEquals(List.of(java, web), system.getWorkshops());
    }

    @Test
    void everySystemCountsItsOwnIds() {
        system.createWorkshop("Java Workshop", "OOP with Java");

        WorkshopSystem anotherSystem = WorkshopSystemFactory.create();
        Workshop first = anotherSystem.createWorkshop("Web Workshop", "HTML and friends");

        assertEquals(1, first.getId());
    }

    @Test
    void associateConnectsBothSides() {
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        Workshop web = system.createWorkshop("Web Workshop", "HTML and friends");

        system.associateWorkshopWithInstructor(dana, java);
        system.associateWorkshopWithInstructor(dana, web);

        assertSame(dana, java.getInstructor());
        assertEquals(List.of(java, web), dana.getWorkshops());
    }

    /** New in EX4: the REST contract says that the instructor of a workshop cannot be replaced. */
    @Test
    void theInstructorOfAWorkshopCannotBeReplaced() {
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        Instructor yossi = system.createInstructor("i2", "Yossi Mizrahi", "yossi@univ.edu");
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        system.associateWorkshopWithInstructor(dana, java);

        assertThrows(ConflictException.class, () -> system.associateWorkshopWithInstructor(yossi, java));

        assertSame(dana, java.getInstructor());
        assertEquals(List.of(java), dana.getWorkshops());
        assertTrue(yossi.getWorkshops().isEmpty());
    }

    @Test
    void associateRejectsNullAndObjectsOfAnotherSystem() {
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");

        // The same ids exist in the other system, but these are not the objects of our system.
        WorkshopSystem anotherSystem = WorkshopSystemFactory.create();
        Instructor foreignInstructor = anotherSystem.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        Workshop foreignWorkshop = anotherSystem.createWorkshop("Java Workshop", "OOP with Java");

        assertThrows(IllegalArgumentException.class, () -> system.associateWorkshopWithInstructor(null, java));
        assertThrows(IllegalArgumentException.class, () -> system.associateWorkshopWithInstructor(dana, null));
        assertThrows(IllegalArgumentException.class, () -> system.associateWorkshopWithInstructor(foreignInstructor, java));
        assertThrows(IllegalArgumentException.class, () -> system.associateWorkshopWithInstructor(dana, foreignWorkshop));

        assertNull(java.getInstructor());
        assertTrue(dana.getWorkshops().isEmpty());
    }

    // ------------------------------------------------------------ teams

    @Test
    void createTeamRegistersTheTeamAndItsMembers() {
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        system.associateWorkshopWithInstructor(dana, java);
        Student alice = system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        Student bob = system.createStudent("s2", "Bob Friedman", "bob@students.edu");
        Student carol = system.createStudent("s3", "Carol Dayan", "carol@students.edu");

        Team alpha = system.createTeam("Alpha", java, List.of("s1", "s2"));

        assertEquals(1, alpha.getId());
        assertEquals("Alpha", alpha.getName());
        assertSame(java, alpha.getWorkshop());
        assertEquals(List.of(alice, bob), alpha.getStudents());
        assertSame(alpha, system.getTeam(1));
        assertEquals(List.of(alpha), system.getTeams());

        assertEquals("Alpha", alice.getTeamName());
        assertSame(dana, alice.getInstructor());
        assertEquals(List.of(bob), alice.getTeamMates());
        assertEquals(List.of(carol), system.getFreeStudents());
    }

    @Test
    void createTeamRejectsInvalidRequests() {
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        system.associateWorkshopWithInstructor(system.createInstructor("i1", "Dana Levi", "dana@univ.edu"), java);
        system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        system.createStudent("s2", "Bob Friedman", "bob@students.edu");
        Workshop foreignWorkshop = WorkshopSystemFactory.create().createWorkshop("Java Workshop", "OOP with Java");

        List<String> membersWithNull = new ArrayList<>();
        membersWithNull.add("s1");
        membersWithNull.add(null);

        assertThrows(IllegalArgumentException.class, () -> system.createTeam(null, java, List.of("s1")));
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("T", null, List.of("s1")));
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("T", foreignWorkshop, List.of("s1")));
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("T", java, null));
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("T", java, List.of()));
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("T", java, List.of("s1", "no-such-student")));
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("T", java, List.of("s1", "s1")));
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("T", java, membersWithNull));

        assertTrue(system.getTeams().isEmpty());
        assertEquals(2, system.getFreeStudents().size());
    }

    @Test
    void studentCannotJoinSecondTeam() {
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        system.associateWorkshopWithInstructor(system.createInstructor("i1", "Dana Levi", "dana@univ.edu"), java);
        system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        system.createStudent("s2", "Bob Friedman", "bob@students.edu");
        system.createTeam("Alpha", java, List.of("s1"));

        assertThrows(IllegalArgumentException.class, () -> system.createTeam("Beta", java, List.of("s2", "s1")));

        assertEquals(1, system.getTeams().size());
    }

    @Test
    void rejectedTeamChangesNothingAndDoesNotUseAnId() {
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        system.associateWorkshopWithInstructor(system.createInstructor("i1", "Dana Levi", "dana@univ.edu"), java);
        Student alice = system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        system.createStudent("s2", "Bob Friedman", "bob@students.edu");

        // s1 is valid and comes first, but the request as a whole is rejected because of the second member.
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("Alpha", java, List.of("s1", "no-such-student")));

        assertNull(alice.getTeamName());
        assertEquals(2, system.getFreeStudents().size());

        // The rejected request did not take id 1.
        Team beta = system.createTeam("Beta", java, List.of("s1", "s2"));
        assertEquals(1, beta.getId());
    }

    // ------------------------------------------------------------ queries

    @Test
    void studentsOfWorkshopAndOfInstructor() {
        Instructor dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        Instructor yossi = system.createInstructor("i2", "Yossi Mizrahi", "yossi@univ.edu");
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        Workshop web = system.createWorkshop("Web Workshop", "HTML and friends");
        Workshop databases = system.createWorkshop("Databases", "SQL");
        system.associateWorkshopWithInstructor(dana, java);
        system.associateWorkshopWithInstructor(dana, web);
        system.associateWorkshopWithInstructor(yossi, databases);
        Student alice = system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        Student bob = system.createStudent("s2", "Bob Friedman", "bob@students.edu");
        Student carol = system.createStudent("s3", "Carol Dayan", "carol@students.edu");
        Student david = system.createStudent("s4", "David Peretz", "david@students.edu");
        system.createTeam("Alpha", java, List.of("s1"));
        system.createTeam("Beta", web, List.of("s2", "s3"));
        system.createTeam("Gamma", java, List.of("s4"));

        assertEquals(List.of(alice, david), system.getStudentsOfWorkshop(1));
        assertEquals(List.of(bob, carol), system.getStudentsOfWorkshop(2));
        assertTrue(system.getStudentsOfWorkshop(3).isEmpty());

        assertEquals(List.of(alice, bob, carol, david), system.getStudentsOfInstructor("i1"));
        assertTrue(system.getStudentsOfInstructor("i2").isEmpty());
    }

    @Test
    void unknownKeysGiveNullOrAnEmptyList() {
        assertNull(system.getInstructor("no-such-id"));
        assertNull(system.getStudent("no-such-id"));
        assertNull(system.getWorkshop(99));
        assertNull(system.getTeam(99));
        assertNull(system.getInstructor(null));
        assertNull(system.getStudent(null));
        assertNull(system.getWorkshop(null));
        assertNull(system.getTeam(null));
        assertTrue(system.getStudentsOfInstructor("no-such-id").isEmpty());
        assertTrue(system.getStudentsOfWorkshop(99).isEmpty());
        assertTrue(system.getStudentsOfInstructor(null).isEmpty());
        assertTrue(system.getStudentsOfWorkshop(null).isEmpty());
    }

    @Test
    void changingReturnedListsDoesNotChangeTheSystem() {
        Workshop java = system.createWorkshop("Java Workshop", "OOP with Java");
        system.associateWorkshopWithInstructor(system.createInstructor("i1", "Dana Levi", "dana@univ.edu"), java);
        system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        system.createTeam("Alpha", java, List.of("s1"));

        system.getInstructors().clear();
        system.getStudents().clear();
        system.getWorkshops().clear();
        system.getTeams().clear();
        system.getStudentsOfWorkshop(1).clear();

        assertEquals(1, system.getInstructors().size());
        assertEquals(1, system.getStudents().size());
        assertEquals(1, system.getWorkshops().size());
        assertEquals(1, system.getTeams().size());
        assertEquals(1, system.getStudentsOfWorkshop(1).size());
    }
}
