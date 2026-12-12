package patmal.workshops.student.impl;

import org.junit.jupiter.api.Test;
import patmal.workshops.api.logic.WorkshopSystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bridge: every call returns a new, empty system that is independent of the others. */
class WorkshopSystemFactoryTest {

    @Test
    void everyCallReturnsANewEmptySystem() {
        WorkshopSystem first = WorkshopSystemFactory.create();
        first.createStudent("s1", "Alice Cohen", "alice@students.edu");

        WorkshopSystem second = WorkshopSystemFactory.create();

        assertNotSame(first, second);
        assertTrue(second.getStudents().isEmpty());
        assertTrue(second.getInstructors().isEmpty());
        assertTrue(second.getWorkshops().isEmpty());
        assertTrue(second.getTeams().isEmpty());
    }

    @Test
    void twoSystemsNeverSeeEachOthersData() {
        WorkshopSystem first = WorkshopSystemFactory.create();
        WorkshopSystem second = WorkshopSystemFactory.create();

        first.createStudent("s1", "Alice Cohen", "alice@students.edu");
        second.createStudent("s2", "Bob Friedman", "bob@students.edu");

        assertNull(first.getStudent("s2"));
        assertNull(second.getStudent("s1"));
        assertNotNull(first.getStudent("s1"));
        // Every system also counts its own ids from 1.
        assertEquals(1, first.createWorkshop("Java Workshop", "OOP with Java").getId());
        assertEquals(1, second.createWorkshop("Web Workshop", "HTML and friends").getId());
    }
}
