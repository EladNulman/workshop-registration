package patmal.workshops.student.impl.logic;

/**
 * The limits of the values, as the contract (openapi.yaml) defines them.
 * <p>
 * They are used twice: in the annotations of the request DTOs of the server, and in {@link Validation}. The second
 * check is needed because not every request passes through a DTO - a line of an imported CSV file does not.
 */
public final class Limits {
    /** An instructor or student id: 1 to 50 letters, digits, - and _. */
    public static final String PERSON_ID_PATTERN = "[A-Za-z0-9_-]{1,50}";
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_EMAIL_LENGTH = 254;
    public static final int MAX_DESCRIPTION_LENGTH = 500;

    /** Constants only - no objects of this class are needed. */
    private Limits() {
    }
}
