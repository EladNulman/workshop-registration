package patmal.workshops.student.impl.logic;

/**
 * The checks that are shared by all the managers.
 * <p>
 * The rule of the system: an invalid request is answered with an {@link IllegalArgumentException},
 * and it is thrown before anything was changed.
 */
final class Validation {

    /** A class with static methods only - no objects of it are needed. */
    private Validation() {
    }

    /**
     * @param what a short description of the value, used in the error message (for example "student id")
     */
    static void requireNonNull(Object value, String what) {
        if (value == null) {
            throw new IllegalArgumentException(what + " must not be null");
        }
    }
}
