package patmal.workshops.student.impl.logic;

import org.apache.commons.validator.routines.EmailValidator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The checks that are shared by all the managers, and the single place where a request is rejected.
 * <p>
 * The rule of the system: an invalid request is answered with an {@link IllegalArgumentException},
 * and it is thrown before anything was changed. Its type tells the kind of the failure:
 * {@link InvalidRequestException}, {@link NotFoundException}, {@link ConflictException} or {@link RuleViolationException}.
 */
final class Validation {
    private static final Logger LOGGER = LogManager.getLogger(Validation.class);
    /** The e-mail validator of the commons-validator library. One shared object is enough: it has no state. */
    private static final EmailValidator EMAIL_VALIDATOR = EmailValidator.getInstance();

    /** A class with static methods only - no objects of it are needed. */
    private Validation() {
    }

    /**
     * Every request that we reject goes through this method, so each of them is written to the log
     * (at warn level) exactly once. A file that cannot be read or written is a different case: it is not
     * an invalid request, and it is reported with an UncheckedIOException by the class that works with the file.
     * <p>
     * The caller chooses the kind of the failure by the exception it passes in. The method returns the exception
     * instead of throwing it, and the caller writes {@code throw Validation.rejected(new ...Exception(...))}.
     * That way the compiler sees the {@code throw} at the place where the method really stops.
     */
    static <E extends IllegalArgumentException> E rejected(E reason) {
        LOGGER.warn("Request rejected: {}", reason.getMessage());
        return reason;
    }

    /**
     * @param what a short description of the value, used in the error message (for example "student id")
     */
    static void requireNonNull(Object value, String what) {
        if (value == null) {
            throw rejected(new InvalidRequestException(what + " must not be null"));
        }
    }

    /**
     * An instructor or a student cannot be created with an invalid e-mail address.
     * The decision what is a valid address is left to the library; it also answers "not valid" for {@code null}.
     */
    static void requireValidEmail(String email) {
        if (!EMAIL_VALIDATOR.isValid(email)) {
            throw rejected(new InvalidRequestException("Invalid e-mail address: " + email));
        }
    }
}
