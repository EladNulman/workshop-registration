package patmal.workshops.student.impl.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the relations between the model objects stay consistent on both sides:
 * workshop - instructor, and team - student.
 */
class ModelRelationsTest {

    // ------------------------------------------------------------ workshop - instructor

    @Test
    void newWorkshopHasNoInstructor() {
        WorkshopImpl workshop = new WorkshopImpl(1, "Java Workshop", "OOP with Java");

        assertNull(workshop.getInstructor());
    }

    @Test
    void setInstructorUpdatesBothSides() {
        InstructorImpl dana = new InstructorImpl("i1", "Dana Levi", "dana@univ.edu");
        WorkshopImpl workshop = new WorkshopImpl(1, "Java Workshop", "OOP with Java");

        workshop.setInstructor(dana);

        assertSame(dana, workshop.getInstructor());
        assertEquals(List.of(workshop), dana.getWorkshops());
    }

    @Test
    void movingWorkshopToAnotherInstructorRemovesItFromTheFirst() {
        InstructorImpl dana = new InstructorImpl("i1", "Dana Levi", "dana@univ.edu");
        InstructorImpl yossi = new InstructorImpl("i2", "Yossi Mizrahi", "yossi@univ.edu");
        WorkshopImpl workshop = new WorkshopImpl(1, "Java Workshop", "OOP with Java");
        workshop.setInstructor(dana);

        workshop.setInstructor(yossi);

        assertSame(yossi, workshop.getInstructor());
        assertTrue(dana.getWorkshops().isEmpty());
        assertEquals(List.of(workshop), yossi.getWorkshops());
    }

    @Test
    void settingTheSameInstructorTwiceKeepsTheWorkshopOnce() {
        InstructorImpl dana = new InstructorImpl("i1", "Dana Levi", "dana@univ.edu");
        WorkshopImpl workshop = new WorkshopImpl(1, "Java Workshop", "OOP with Java");

        workshop.setInstructor(dana);
        workshop.setInstructor(dana);

        assertEquals(1, dana.getWorkshops().size());
    }

    @Test
    void instructorKeepsItsWorkshopsInTheOrderTheyWereGiven() {
        InstructorImpl dana = new InstructorImpl("i1", "Dana Levi", "dana@univ.edu");
        WorkshopImpl java = new WorkshopImpl(1, "Java Workshop", "OOP with Java");
        WorkshopImpl web = new WorkshopImpl(2, "Web Workshop", "HTML and friends");

        java.setInstructor(dana);
        web.setInstructor(dana);

        assertEquals(List.of(java, web), dana.getWorkshops());
    }

    // ------------------------------------------------------------ team - student

    @Test
    void newStudentIsFree() {
        StudentImpl alice = new StudentImpl("s1", "Alice Cohen", "alice@students.edu");

        assertTrue(alice.isFree());
        assertNull(alice.getTeamName());
        assertNull(alice.getInstructor());
        assertTrue(alice.getTeamMates().isEmpty());
    }

    @Test
    void creatingTeamPutsEveryMemberInIt() {
        StudentImpl alice = new StudentImpl("s1", "Alice Cohen", "alice@students.edu");
        StudentImpl bob = new StudentImpl("s2", "Bob Friedman", "bob@students.edu");
        WorkshopImpl workshop = new WorkshopImpl(1, "Java Workshop", "OOP with Java");

        TeamImpl team = new TeamImpl(1, "Alpha", workshop, List.of(alice, bob));

        assertEquals(List.of(alice, bob), team.getStudents());
        assertSame(workshop, team.getWorkshop());
        assertFalse(alice.isFree());
        assertEquals("Alpha", alice.getTeamName());
        assertEquals("Alpha", bob.getTeamName());
    }

    @Test
    void teamMatesAreTheOtherMembersOnly() {
        StudentImpl alice = new StudentImpl("s1", "Alice Cohen", "alice@students.edu");
        StudentImpl bob = new StudentImpl("s2", "Bob Friedman", "bob@students.edu");
        StudentImpl carol = new StudentImpl("s3", "Carol Dayan", "carol@students.edu");
        new TeamImpl(1, "Alpha", new WorkshopImpl(1, "Java Workshop", "OOP with Java"), List.of(alice, bob, carol));

        assertEquals(List.of(bob, carol), alice.getTeamMates());
        assertEquals(List.of(alice, carol), bob.getTeamMates());
    }

    @Test
    void studentInstructorIsComputedFromTheWorkshopOfTheTeam() {
        InstructorImpl dana = new InstructorImpl("i1", "Dana Levi", "dana@univ.edu");
        StudentImpl alice = new StudentImpl("s1", "Alice Cohen", "alice@students.edu");
        WorkshopImpl workshop = new WorkshopImpl(1, "Java Workshop", "OOP with Java");
        new TeamImpl(1, "Alpha", workshop, List.of(alice));

        // The workshop has no instructor yet, so the student has none either.
        assertNull(alice.getInstructor());

        // The instructor arrives after the team was created - the student sees it without any update.
        workshop.setInstructor(dana);
        assertSame(dana, alice.getInstructor());
    }

    // ------------------------------------------------------------ returned lists are copies

    @Test
    void changingReturnedListsDoesNotChangeTheModel() {
        InstructorImpl dana = new InstructorImpl("i1", "Dana Levi", "dana@univ.edu");
        StudentImpl alice = new StudentImpl("s1", "Alice Cohen", "alice@students.edu");
        WorkshopImpl workshop = new WorkshopImpl(1, "Java Workshop", "OOP with Java");
        workshop.setInstructor(dana);
        TeamImpl team = new TeamImpl(1, "Alpha", workshop, List.of(alice));

        dana.getWorkshops().clear();
        team.getStudents().clear();

        assertEquals(1, dana.getWorkshops().size());
        assertEquals(1, team.getStudents().size());
    }
}
