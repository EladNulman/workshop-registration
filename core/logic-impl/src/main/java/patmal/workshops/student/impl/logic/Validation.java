package patmal.workshops.student.impl.logic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The checks that are shared by all the managers, and the single place where a request is rejected.
 * <p>
 * The rule of the system: an invalid request is answered with an {@link IllegalArgumentException},
 * and it is thrown before anything was changed.
 */
final class Validation {
    private static final Logger LOGGER = LogManager.getLogger(Validation.class);

    /** A class with static methods only - no objects of it are needed. */
    private Validation() {
    }

    /**
     * Every rejection in the module goes through this method, so every rejected operation is written to the log
     * (at warn level) exactly once.
     * <p>
     * The method returns the exception instead of throwing it, and the caller writes
     * {@code throw Validation.rejected(...)}. That way the compiler sees the {@code throw} at the place
     * where the method really stops.
     */
    static IllegalArgumentException rejected(String reason) {
        LOGGER.warn("Request rejected: {}", reason);
        return new IllegalArgumentException(reason);
    }

    /**
     * @param what a short description of the value, used in the error message (for example "student id")
     */
    static void requireNonNull(Object value, String what) {
        if (value == null) {
            throw rejected(what + " must not be null");
        }
    }
}
