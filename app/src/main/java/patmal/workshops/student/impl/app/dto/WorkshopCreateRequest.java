package patmal.workshops.student.impl.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import patmal.workshops.student.impl.logic.Limits;

/** The body of POST /api/workshops. The description is optional. */
public record WorkshopCreateRequest(
        @NotBlank @Size(max = Limits.MAX_NAME_LENGTH) String name,
        @Size(max = Limits.MAX_DESCRIPTION_LENGTH) String description) {
}
