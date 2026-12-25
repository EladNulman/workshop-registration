package patmal.workshops.student.impl.logic;

/**
 * The request is well formed, but a rule of the system forbids it: the size of a team, the limit of an instructor...
 * <p>
 * It is an {@link IllegalArgumentException}, because the Java API says that every invalid operation throws one.
 * The type only adds which kind of failure it is; the server answers it with the HTTP status 422.
 */
public class RuleViolationException extends IllegalArgumentException {
    public RuleViolationException(String message) {
        super(message);
    }
}
