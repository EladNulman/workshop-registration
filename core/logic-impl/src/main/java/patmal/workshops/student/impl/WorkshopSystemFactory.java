package patmal.workshops.student.impl;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.student.impl.logic.WorkshopSystemConfig;

/**
 * The bridge: hands out a {@link WorkshopSystem} to code that knows nothing about Spring.
 * <p>
 * The system is made of beans, and a bean cannot be created with new: its dependencies are passed in by the
 * Spring container. Code that is not a Spring program - like the tester of the course, which finds this class by
 * its fixed name - calls {@link #create()} instead, and gets an ordinary {@link WorkshopSystem}, with no Spring
 * types. (Our own application does not need the bridge: it starts the container itself.)
 */
public final class WorkshopSystemFactory {

    /** A class with a static method only - no objects of it are needed. */
    private WorkshopSystemFactory() {
    }

    /**
     * Starts a new Spring container and returns the {@link WorkshopSystem} bean from it.
     * <p>
     * Every call starts a new container, and a new container creates new beans - a new repository, new managers
     * and a new facade. So every call returns a new, empty system with its own data. Nothing is kept in a
     * static field.
     * <p>
     * The container is not closed here, on purpose: the caller keeps working with the system after this method
     * returns, and closing the container would end the life of its beans. The caller sees no Spring types and
     * cannot close it; when nothing refers to the system any more, the garbage collector can free all of it.
     */
    @SuppressWarnings("resource") // the container must stay open - see above
    public static WorkshopSystem create() {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(WorkshopSystemConfig.class);
        return context.getBean(WorkshopSystem.class);
    }
}
