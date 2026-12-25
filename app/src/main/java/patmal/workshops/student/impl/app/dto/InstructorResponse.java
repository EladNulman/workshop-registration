package patmal.workshops.student.impl.app.dto;

import java.util.List;

public record InstructorResponse(String id, String name, String email, List<Integer> workshopIds) {
}
