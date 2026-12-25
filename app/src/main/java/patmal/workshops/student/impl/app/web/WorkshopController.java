package patmal.workshops.student.impl.app.web;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Workshop;
import patmal.workshops.student.impl.app.dto.DtoMapper;
import patmal.workshops.student.impl.app.dto.InstructorAssociationRequest;
import patmal.workshops.student.impl.app.dto.PageResponse;
import patmal.workshops.student.impl.app.dto.StudentResponse;
import patmal.workshops.student.impl.app.dto.WorkshopCreateRequest;
import patmal.workshops.student.impl.app.dto.WorkshopResponse;

/** /api/workshops. About the lock, see {@link InstructorController}. */
@RestController
@RequestMapping("/api/workshops")
class WorkshopController {
    private final WorkshopSystem system;
    private final Finder finder;
    private final DtoMapper mapper;

    @Autowired
    WorkshopController(WorkshopSystem system, Finder finder, DtoMapper mapper) {
        this.system = system;
        this.finder = finder;
        this.mapper = mapper;
    }

    @PostMapping
    ResponseEntity<WorkshopResponse> create(@Valid @RequestBody WorkshopCreateRequest request) {
        synchronized (system) {
            Workshop workshop = system.createWorkshop(request.name(), request.description());
            return Responses.created(workshop.getId(), mapper.toResponse(workshop));
        }
    }

    @GetMapping
    PageResponse<WorkshopResponse> list() {
        synchronized (system) {
            return PageResponse.ofAll(system.getWorkshops().stream().map(mapper::toResponse).toList());
        }
    }

    @GetMapping("/{id}")
    WorkshopResponse get(@PathVariable Integer id) {
        synchronized (system) {
            return mapper.toResponse(finder.workshop(id));
        }
    }

    @PutMapping("/{id}/instructor")
    WorkshopResponse setInstructor(@PathVariable Integer id, @Valid @RequestBody InstructorAssociationRequest request) {
        synchronized (system) {
            Workshop workshop = finder.workshop(id);
            system.associateWorkshopWithInstructor(finder.instructor(request.instructorId()), workshop);
            return mapper.toResponse(workshop);
        }
    }

    @GetMapping("/{id}/students")
    PageResponse<StudentResponse> students(@PathVariable Integer id) {
        synchronized (system) {
            Workshop workshop = finder.workshop(id);
            return PageResponse.ofAll(mapper.toResponses(system.getStudentsOfWorkshop(workshop.getId())));
        }
    }

    @GetMapping("/{id}/interested-students")
    PageResponse<StudentResponse> interestedStudents(@PathVariable Integer id) {
        synchronized (system) {
            Workshop workshop = finder.workshop(id);
            return PageResponse.ofAll(mapper.toResponses(system.getStudentsInterestedInWorkshop(workshop.getId())));
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Integer id) {
        system.deleteWorkshop(id);
    }
}
