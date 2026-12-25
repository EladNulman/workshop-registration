package patmal.workshops.student.impl.app.dto;

import java.util.List;

/** For a free student teamId, teamName and instructorId are {@code null}, and teamMateIds is empty. */
public record StudentResponse(String id, String name, String email, Integer teamId, String teamName,
                              String instructorId, List<String> teamMateIds, List<Integer> preferredWorkshopIds) {
}
