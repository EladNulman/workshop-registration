package patmal.workshops.student.impl.logic;

import org.junit.jupiter.api.Test;
import patmal.workshops.student.impl.model.InstructorImpl;
import patmal.workshops.student.impl.model.StudentImpl;
import patmal.workshops.student.impl.model.TeamImpl;
import patmal.workshops.student.impl.model.WorkshopImpl;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The in-memory storage on its own: it stores, finds and hands out ids - and has no rules. */
class InMemoryRepositoryManagerTest {
    private final RepositoryManager repository = new InMemoryRepositoryManager();

    @Test
    void savedObjectsAreFoundByTheirIdAndListedInSaveOrder() {
        InstructorImpl dana = new InstructorImpl("i1", "Dana Levi", "dana@univ.edu");
        StudentImpl bob = new StudentImpl("s2", "Bob Friedman", "bob@students.edu");
        StudentImpl alice = new StudentImpl("s1", "Alice Cohen", "alice@students.edu");
        WorkshopImpl java = new WorkshopImpl(1, "Java Workshop", "OOP with Java");
        TeamImpl alpha = new TeamImpl(1, "Alpha", java, List.of(alice));

        repository.saveInstructor(dana);
        repository.saveStudent(bob);
        repository.saveStudent(alice);
        repository.saveWorkshop(java);
        repository.saveTeam(alpha);

        assertSame(dana, repository.findInstructor("i1"));
        assertSame(alice, repository.findStudent("s1"));
        assertSame(java, repository.findWorkshop(1));
        assertSame(alpha, repository.findTeam(1));
        assertEquals(List.of(bob, alice), repository.findAllStudents(), "the order of saving, not of the ids");
        assertEquals(List.of(dana), repository.findAllInstructors());
        assertEquals(List.of(java), repository.findAllWorkshops());
        assertEquals(List.of(alpha), repository.findAllTeams());
    }

    @Test
    void missingKeysGiveNull() {
        assertNull(repository.findInstructor("no-such-id"));
        assertNull(repository.findStudent(null));
        assertNull(repository.findWorkshop(99));
        assertNull(repository.findTeam(null));
    }

    @Test
    void idsStartAtOneAndEveryKindCountsOnItsOwn() {
        assertEquals(1, repository.nextWorkshopId());
        assertEquals(2, repository.nextWorkshopId());
        assertEquals(1, repository.nextTeamId(), "the teams have their own counter");
        assertEquals(1, new InMemoryRepositoryManager().nextWorkshopId(), "every repository has its own counters");
    }

    @Test
    void changingReturnedListsDoesNotChangeTheRepository() {
        repository.saveStudent(new StudentImpl("s1", "Alice Cohen", "alice@students.edu"));

        repository.findAllStudents().clear();

        assertEquals(1, repository.findAllStudents().size());
        assertTrue(repository.findAllTeams().isEmpty());
    }
}
