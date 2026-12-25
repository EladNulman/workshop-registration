package patmal.workshops.student.impl.app.dto;

/** @param instructorId {@code null} while the workshop has no instructor */
public record WorkshopResponse(Integer id, String name, String description, String instructorId) {
}
