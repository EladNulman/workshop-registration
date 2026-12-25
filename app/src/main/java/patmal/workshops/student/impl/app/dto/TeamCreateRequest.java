package patmal.workshops.student.impl.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.UniqueElements;
import patmal.workshops.student.impl.logic.Limits;

import java.util.List;

/**
 * The body of POST /api/teams. The number of students is not checked here: a team that is too small or too big is
 * a broken rule of the system (422) and not a wrong request (400), so it is left to the logic.
 * The same student twice is a wrong request, and it is found here, before anything is looked up.
 */
public record TeamCreateRequest(
        @NotBlank @Size(max = Limits.MAX_NAME_LENGTH) String name,
        @NotNull Integer workshopId,
        @NotNull @UniqueElements List<@NotNull @Pattern(regexp = Limits.PERSON_ID_PATTERN) String> studentIds) {
}
