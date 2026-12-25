package patmal.workshops.student.impl.app.dto;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.UniqueElements;

import java.util.List;

/** The body of PUT /api/students/{id}/preferences. The list may be empty, but it may not be missing or have an id twice. */
public record PreferencesUpdateRequest(@NotNull @UniqueElements List<@NotNull Integer> workshopIds) {
}
