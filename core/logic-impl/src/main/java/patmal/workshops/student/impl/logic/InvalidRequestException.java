package patmal.workshops.student.impl.logic;

/**
 * The request itself is wrong: a missing or invalid value, or the same id twice in a list.
 * <p>
 * It is an {@link IllegalArgumentException}, because the Java API says that every invalid operation throws one.
 * The type only adds which kind of failure it is; the server answers it with the HTTP status 400.
 */
public class InvalidRequestException extends IllegalArgumentException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
