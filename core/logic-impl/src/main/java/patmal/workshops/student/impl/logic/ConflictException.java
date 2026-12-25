package patmal.workshops.student.impl.logic;

/**
 * The request conflicts with data that exists: an id that is taken, a student that is already in a team...
 * <p>
 * It is an {@link IllegalArgumentException}, because the Java API says that every invalid operation throws one.
 * The type only adds which kind of failure it is; the server answers it with the HTTP status 409.
 */
public class ConflictException extends IllegalArgumentException {
    public ConflictException(String message) {
        super(message);
    }
}
