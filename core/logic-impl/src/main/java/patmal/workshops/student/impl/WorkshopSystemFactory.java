package patmal.workshops.student.impl;

import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.student.impl.logic.WorkshopSystemImpl;

/**
 * The bridge: hands out a {@link WorkshopSystem} to code that does not know how the system is built.
 * <p>
 * The tester of the course finds this class by its fixed name and calls {@link #create()} to get a system.
 * The caller receives the API type only.
 */
public final class WorkshopSystemFactory {

    /** A class with a static method only - no objects of it are needed. */
    private WorkshopSystemFactory() {
    }

    /** A new, empty system on every call, with its own data. Nothing is kept in a static field. */
    public static WorkshopSystem create() {
        return new WorkshopSystemImpl();
    }
}
