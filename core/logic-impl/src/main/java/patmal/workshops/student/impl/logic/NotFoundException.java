package patmal.workshops.student.impl.logic;

/**
 * The request names something that does not exist.
 * <p>
 * It is an {@link IllegalArgumentException}, because the Java API says that every invalid operation throws one.
 * The type only adds which kind of failure it is; the server answers it with the HTTP status 404.
 */
public class NotFoundException extends IllegalArgumentException {
    public NotFoundException(String message) {
        super(message);
    }
}
