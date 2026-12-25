package patmal.workshops.student.impl.app.web;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Instructor;
import patmal.workshops.student.impl.app.dto.DtoMapper;
import patmal.workshops.student.impl.app.dto.InstructorResponse;
import patmal.workshops.student.impl.app.dto.PageResponse;
import patmal.workshops.student.impl.app.dto.PersonCreateRequest;
import patmal.workshops.student.impl.app.dto.StudentResponse;

/**
 * /api/instructors.
 * <p>
 * True for all the controllers: they hold no rules and catch no exceptions (see {@link ApiExceptionHandler}).
 * The model objects can be changed by other requests at the same time, so finding an object, using it and
 * converting it to a DTO is one step under the lock of the system: {@code synchronized (system)}.
 * Reading the request and writing the answer happen outside of it, so a slow client does not hold up the others.
 */
@RestController
@RequestMapping("/api/instructors")
class InstructorController {
    private final WorkshopSystem system;
    private final Finder finder;
    private final DtoMapper mapper;

    @Autowired
    InstructorController(WorkshopSystem system, Finder finder, DtoMapper mapper) {
        this.system = system;
        this.finder = finder;
        this.mapper = mapper;
    }

    @PostMapping
    ResponseEntity<InstructorResponse> create(@Valid @RequestBody PersonCreateRequest request) {
        synchronized (system) {
            Instructor instructor = system.createInstructor(request.id(), request.name(), request.email());
            return Responses.created(instructor.getId(), mapper.toResponse(instructor));
        }
    }

    @GetMapping
    PageResponse<InstructorResponse> list() {
        synchronized (system) {
            return PageResponse.ofAll(system.getInstructors().stream().map(mapper::toResponse).toList());
        }
    }

    @GetMapping("/{id}")
    InstructorResponse get(@PathVariable String id) {
        synchronized (system) {
            return mapper.toResponse(finder.instructor(id));
        }
    }

    @GetMapping("/{id}/students")
    PageResponse<StudentResponse> students(@PathVariable String id) {
        synchronized (system) {
            Instructor instructor = finder.instructor(id);
            return PageResponse.ofAll(mapper.toResponses(system.getStudentsOfInstructor(instructor.getId())));
        }
    }
}
