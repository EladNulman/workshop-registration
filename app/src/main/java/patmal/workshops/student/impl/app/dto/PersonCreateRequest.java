package patmal.workshops.student.impl.app.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import patmal.workshops.student.impl.logic.Limits;

/**
 * The body of POST /api/instructors and of POST /api/students (InstructorCreate and StudentCreate in the contract,
 * which are the same). {@code @Email} is a first check; the logic checks the address again with commons-validator,
 * which is stricter.
 */
public record PersonCreateRequest(
        @NotNull @Pattern(regexp = Limits.PERSON_ID_PATTERN) String id,
        @NotBlank @Size(max = Limits.MAX_NAME_LENGTH) String name,
        @NotBlank @Email @Size(max = Limits.MAX_EMAIL_LENGTH) String email) {
}
