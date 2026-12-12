package patmal.workshops.student.impl.logic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.WorkshopSystemFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rules of EX3, checked in createTeam, with the settings of application.properties:
 * 1 to 3 students in a team, at most 5 students per instructor, and a team needs a workshop with an instructor.
 */
class TeamRulesTest {
    private WorkshopSystem system;
    private Instructor dana;
    private Workshop java;
    private Workshop web;
    private Workshop databases;
    private Workshop mobile;

    /**
     * <pre>
     * i1 Dana  : workshop 1 Java, workshop 2 Web
     * i2 Yossi : workshop 3 Databases
     * workshop 4 Mobile: no instructor
     * students s1 .. s10, all free
     * </pre>
     */
    @BeforeEach
    void createSystem() {
        system = WorkshopSystemFactory.create();
        dana = system.createInstructor("i1", "Dana Levi", "dana@univ.edu");
        Instructor yossi = system.createInstructor("i2", "Yossi Mizrahi", "yossi@univ.edu");
        java = system.createWorkshop("Java Workshop", "OOP with Java");
        web = system.createWorkshop("Web Workshop", "HTML and friends");
        databases = system.createWorkshop("Databases", "SQL");
        mobile = system.createWorkshop("Mobile Apps", "Apps for phones");
        system.associateWorkshopWithInstructor(dana, java);
        system.associateWorkshopWithInstructor(dana, web);
        system.associateWorkshopWithInstructor(yossi, databases);
        for (int i = 1; i <= 10; i++) {
            system.createStudent("s" + i, "Student " + i, "s" + i + "@students.edu");
        }
    }

    // ------------------------------------------------------------ team size

    @Test
    void teamsOfOneAndOfThreeStudentsAreAccepted() {
        Team small = system.createTeam("Small", java, List.of("s1"));
        Team big = system.createTeam("Big", java, List.of("s2", "s3", "s4"));

        assertEquals(1, small.getStudents().size());
        assertEquals(3, big.getStudents().size());
    }

    @Test
    void teamOfFourIsRejectedAndChangesNothing() {
        assertThrows(IllegalArgumentException.class,
                () -> system.createTeam("Too Big", java, List.of("s1", "s2", "s3", "s4")));

        assertTrue(system.getTeams().isEmpty());
        assertEquals(10, system.getFreeStudents().size(), "nobody was put into a team");
        assertEquals(1, system.createTeam("Alpha", java, List.of("s1")).getId(), "no id was used");
    }

    @Test
    void emptyTeamIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("Nobody", java, List.of()));

        assertTrue(system.getTeams().isEmpty());
    }

    // ------------------------------------------------------------ students per instructor

    @Test
    void instructorCanReachExactlyFiveStudentsOverAllOfTheirWorkshops() {
        system.createTeam("Alpha", java, List.of("s1", "s2", "s3"));
        system.createTeam("Beta", web, List.of("s4", "s5"));

        assertEquals(5, system.getStudentsOfInstructor("i1").size());
    }

    @Test
    void oneMoreStudentIsRejectedEvenInAnotherWorkshopOfTheSameInstructor() {
        system.createTeam("Alpha", java, List.of("s1", "s2", "s3"));
        system.createTeam("Beta", java, List.of("s4", "s5"));

        // Web is another workshop, but it is Dana's as well.
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("Gamma", web, List.of("s6")));

        assertNull(system.getStudent("s6").getTeamName(), "s6 is still free");
        assertEquals(2, system.getTeams().size(), "no team was created");
        assertEquals(5, system.getStudentsOfInstructor("i1").size());
    }

    @Test
    void theLimitCountsStudentsAndNotTeams() {
        system.createTeam("Alpha", java, List.of("s1", "s2", "s3"));

        // 3 + 2 = 5 is fine, 3 + 3 = 6 is not - even though both would be the second team.
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("Beta", web, List.of("s4", "s5", "s6")));
        system.createTeam("Beta", web, List.of("s4", "s5"));

        assertEquals(5, system.getStudentsOfInstructor("i1").size());
    }

    @Test
    void anotherInstructorIsNotAffected() {
        system.createTeam("Alpha", java, List.of("s1", "s2", "s3"));
        system.createTeam("Beta", web, List.of("s4", "s5"));

        // Dana is full, Yossi still has room for 5.
        system.createTeam("Gamma", databases, List.of("s6", "s7", "s8"));
        system.createTeam("Delta", databases, List.of("s9", "s10"));

        assertEquals(5, system.getStudentsOfInstructor("i2").size());
    }

    // ------------------------------------------------------------ a workshop needs an instructor

    @Test
    void teamCannotRegisterToWorkshopWithoutInstructor() {
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("Early Birds", mobile, List.of("s1")));

        assertNull(system.getStudent("s1").getTeamName());
        assertTrue(system.getTeams().isEmpty());
        assertTrue(system.getStudentsOfWorkshop(mobile.getId()).isEmpty());
    }

    @Test
    void afterTheWorkshopGetsAnInstructorTheSameTeamCanRegister() {
        assertThrows(IllegalArgumentException.class, () -> system.createTeam("Early Birds", mobile, List.of("s1")));

        system.associateWorkshopWithInstructor(dana, mobile);
        Team team = system.createTeam("Early Birds", mobile, List.of("s1"));

        assertEquals(1, team.getId(), "the rejected request did not use an id");
        assertSame(dana, system.getStudent("s1").getInstructor());
    }
}
