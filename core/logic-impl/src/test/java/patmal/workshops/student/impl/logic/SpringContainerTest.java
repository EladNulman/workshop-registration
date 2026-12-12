package patmal.workshops.student.impl.logic;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import patmal.workshops.api.logic.WorkshopSystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/** How the Spring container builds the system from {@link WorkshopSystemConfig}. */
class SpringContainerTest {

    @Test
    void theContainerHoldsOneFacadeAndItIsOurImplementation() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(WorkshopSystemConfig.class)) {
            WorkshopSystem system = context.getBean(WorkshopSystem.class);

            assertInstanceOf(WorkshopSystemImpl.class, system);
            // A bean is a singleton inside its container: asking again gives the same object.
            assertSame(system, context.getBean(WorkshopSystem.class));
        }
    }

    @Test
    void theDataIsStoredInTheRepositoryBean() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(WorkshopSystemConfig.class)) {
            WorkshopSystem system = context.getBean(WorkshopSystem.class);
            RepositoryManager repository = context.getBean(RepositoryManager.class);

            system.createStudent("s1", "Alice Cohen", "alice@students.edu");
            system.createWorkshop("Java Workshop", "OOP with Java");

            // The managers wrote to the one repository of the container - the in-memory one.
            assertInstanceOf(InMemoryRepositoryManager.class, repository);
            assertSame(system.getStudent("s1"), repository.findStudent("s1"));
            assertSame(system.getWorkshop(1), repository.findWorkshop(1));
        }
    }

    @Test
    void twoContainersHaveTwoSeparateSystems() {
        try (AnnotationConfigApplicationContext first = new AnnotationConfigApplicationContext(WorkshopSystemConfig.class);
             AnnotationConfigApplicationContext second = new AnnotationConfigApplicationContext(WorkshopSystemConfig.class)) {
            assertNotSame(first.getBean(WorkshopSystem.class), second.getBean(WorkshopSystem.class));
            assertNotSame(first.getBean(RepositoryManager.class), second.getBean(RepositoryManager.class));
        }
    }

    @Test
    void theSettingsAreReadFromApplicationProperties() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(WorkshopSystemConfig.class)) {
            // @PropertySource loaded the file into the environment of the container, where @Value finds the keys.
            assertEquals("1", context.getEnvironment().getProperty("team.min-students"));
            assertEquals("3", context.getEnvironment().getProperty("team.max-students"));
            assertEquals("5", context.getEnvironment().getProperty("instructor.max-students"));
        }
    }
}
