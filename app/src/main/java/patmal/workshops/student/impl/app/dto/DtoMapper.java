package patmal.workshops.student.impl.app.dto;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.api.model.Person;
import patmal.workshops.api.model.Student;
import patmal.workshops.api.model.Team;
import patmal.workshops.api.model.Workshop;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts the model objects to the response DTOs, in which objects refer to each other by id. The model objects
 * themselves are never written to a response: they point at each other in circles.
 */
@Component
public class DtoMapper {
    private final WorkshopSystem system;

    @Autowired
    public DtoMapper(WorkshopSystem system) {
        this.system = system;
    }

    public InstructorResponse toResponse(Instructor instructor) {
        List<Integer> workshopIds = instructor.getWorkshops().stream().map(Workshop::getId).toList();
        return new InstructorResponse(instructor.getId(), instructor.getName(), instructor.getEmail(), workshopIds);
    }

    public WorkshopResponse toResponse(Workshop workshop) {
        return new WorkshopResponse(workshop.getId(), workshop.getName(), workshop.getDescription(),
                idOrNull(workshop.getInstructor()));
    }

    public TeamResponse toResponse(Team team) {
        return new TeamResponse(team.getId(), team.getName(), team.getWorkshop().getId(), idsOf(team.getStudents()));
    }

    public StudentResponse toResponse(Student student) {
        return toResponses(List.of(student)).getFirst();
    }

    /**
     * The Student interface tells the name of the team but not its id. So we go over the teams once, and note the
     * id of the team of every member; a free student is simply not in the map.
     */
    public List<StudentResponse> toResponses(List<Student> students) {
        Map<String, Integer> teamIdByStudentId = new HashMap<>();
        for (Team team : system.getTeams()) {
            for (Student member : team.getStudents()) {
                teamIdByStudentId.put(member.getId(), team.getId());
            }
        }
        return students.stream()
                .map(student -> new StudentResponse(student.getId(), student.getName(), student.getEmail(),
                        teamIdByStudentId.get(student.getId()), student.getTeamName(), idOrNull(student.getInstructor()),
                        idsOf(student.getTeamMates()), student.getPreferredWorkshopIds()))
                .toList();
    }

    private static List<String> idsOf(List<Student> students) {
        return students.stream().map(Person::getId).toList();
    }

    private static String idOrNull(Instructor instructor) {
        return instructor == null ? null : instructor.getId();
    }
}
