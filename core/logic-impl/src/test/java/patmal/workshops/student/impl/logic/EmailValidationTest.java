package patmal.workshops.student.impl.logic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.student.impl.WorkshopSystemFactory;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** New in EX2: a student or an instructor cannot be created with an invalid e-mail address. */
class EmailValidationTest {
    private WorkshopSystem system;

    @BeforeEach
    void createEmptySystem() {
        system = WorkshopSystemFactory.create();
    }

    /** Addresses that must be rejected. List.of does not accept null, so a regular list is used. */
    private static List<String> invalidEmails() {
        List<String> emails = new ArrayList<>();
        emails.add(null);
        emails.add("");
        emails.add("   ");
        emails.add("plainaddress");
        emails.add("missing-at.example.com");
        emails.add("@no-local-part.com");
        emails.add("no-domain@");
        emails.add("two@@example.com");
        emails.add("spaces in@example.com");
        emails.add("name@no-such-tld.qqqq");
        return emails;
    }

    @Test
    void invalidEmailIsRejectedForStudents() {
        for (String email : invalidEmails()) {
            assertThrows(IllegalArgumentException.class,
                    () -> system.createStudent("s1", "Alice Cohen", email),
                    "should be rejected: " + email);
        }

        assertTrue(system.getStudents().isEmpty());
        assertNull(system.getStudent("s1"));
    }

    @Test
    void invalidEmailIsRejectedForInstructors() {
        for (String email : invalidEmails()) {
            assertThrows(IllegalArgumentException.class,
                    () -> system.createInstructor("i1", "Dana Levi", email),
                    "should be rejected: " + email);
        }

        assertTrue(system.getInstructors().isEmpty());
        assertNull(system.getInstructor("i1"));
    }

    @Test
    void validEmailsAreAccepted() {
        system.createStudent("s1", "Alice Cohen", "alice@students.edu");
        system.createStudent("s2", "Bob Friedman", "first.last+tag@mail.example.com");
        system.createInstructor("i1", "Ian", "Ian@Univ.EDU");
        system.createInstructor("i2", "Dana Levi", "dana.levi@cs.mta.ac.il");

        assertEquals(2, system.getStudents().size());
        assertEquals(2, system.getInstructors().size());
    }

    @Test
    void theSameIdCanBeUsedAfterRejectedAttempt() {
        // The rejected call must not leave anything behind - not even a "taken" id.
        assertThrows(IllegalArgumentException.class, () -> system.createStudent("s1", "Alice Cohen", "not-an-email"));

        system.createStudent("s1", "Alice Cohen", "alice@students.edu");

        assertNotNull(system.getStudent("s1"));
        assertEquals("alice@students.edu", system.getStudent("s1").getEmail());
    }
}
