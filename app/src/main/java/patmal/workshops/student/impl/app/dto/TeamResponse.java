package patmal.workshops.student.impl.app.dto;

import java.util.List;

public record TeamResponse(Integer id, String name, Integer workshopId, List<String> studentIds) {
}
