package patmal.workshops.student.impl.model;

import patmal.workshops.api.model.Person;

/**
 * The details that every person in the system has: id, name and e-mail.
 * <p>
 * It is the common base of {@link InstructorImpl} and {@link StudentImpl}, so these three fields are written once.
 * The class is abstract because a "person" that is neither an instructor nor a student does not exist in the system.
 * The fields are final: the details of a person never change after the creation.
 */
public abstract class PersonImpl implements Person {
    private final String id;
    private final String name;
    private final String email;

    protected PersonImpl(String id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getEmail() {
        return email;
    }

    /** For log lines and debugging, for example {@code StudentImpl[s1, Alice Cohen]}. */
    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + id + ", " + name + "]";
    }
}
