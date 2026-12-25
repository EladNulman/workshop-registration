package patmal.workshops.student.impl.app.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.logic.NotFoundException;

/**
 * Finds the object that an id of a request names. The Java API answers an unknown id with {@code null}, and the REST
 * contract answers it with 404 - this class is the one place that translates between the two.
 */
@Component
class Finder {
    private final WorkshopSystem system;

    @Autowired
    Finder(WorkshopSystem system) {
        this.system = system;
    }

    Instructor instructor(String id) {
        return require(system.getInstructor(id), "instructor", id);
    }

    Student student(String id) {
        return require(system.getStudent(id), "student", id);
    }

    Workshop workshop(Integer id) {
        return require(system.getWorkshop(id), "workshop", id);
    }

    Team team(Integer id) {
        return require(system.getTeam(id), "team", id);
    }

    private static <T> T require(T found, String what, Object id) {
        if (found == null) {
            throw new NotFoundException("Unknown " + what + ": " + id);
        }
        return found;
    }
}
