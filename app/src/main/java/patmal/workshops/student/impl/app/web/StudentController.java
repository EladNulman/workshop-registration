package patmal.workshops.student.impl.app.web;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import patmal.workshops.api.logic.WorkshopSystem;
import patmal.workshops.api.model.Student;
import patmal.workshops.student.impl.app.dto.DtoMapper;
import patmal.workshops.student.impl.app.dto.PageResponse;
import patmal.workshops.student.impl.app.dto.PersonCreateRequest;
import patmal.workshops.student.impl.app.dto.PreferencesUpdateRequest;
import patmal.workshops.student.impl.app.dto.StudentResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** /api/students. About the lock, see {@link InstructorController}. */
@RestController
@RequestMapping("/api/students")
class StudentController {
    private final WorkshopSystem system;
    private final Finder finder;
    private final DtoMapper mapper;

    @Autowired
    StudentController(WorkshopSystem system, Finder finder, DtoMapper mapper) {
        this.system = system;
        this.finder = finder;
        this.mapper = mapper;
    }

    @PostMapping
    ResponseEntity<StudentResponse> create(@Valid @RequestBody PersonCreateRequest request) {
        synchronized (system) {
            Student student = system.createStudent(request.id(), request.name(), request.email());
            return Responses.created(student.getId(), mapper.toResponse(student));
        }
    }

    /** @param free true: only the free students, false: only the students in a team, missing: all of them */
    @GetMapping
    PageResponse<StudentResponse> list(@RequestParam(required = false) Boolean free) {
        synchronized (system) {
            List<Student> students = new ArrayList<>(Boolean.TRUE.equals(free) ? system.getFreeStudents() : system.getStudents());
            if (Boolean.FALSE.equals(free)) {
                students.removeAll(system.getFreeStudents());
            }
            return PageResponse.ofAll(mapper.toResponses(students));
        }
    }

    @GetMapping("/{id}")
    StudentResponse get(@PathVariable String id) {
        synchronized (system) {
            return mapper.toResponse(finder.student(id));
        }
    }

    @PutMapping("/{id}/preferences")
    StudentResponse updatePreferences(@PathVariable String id, @Valid @RequestBody PreferencesUpdateRequest request) {
        synchronized (system) {
            return mapper.toResponse(system.updateStudentPreferences(id, request.workshopIds()));
        }
    }

    /**
     * Bonus. The import of the Java API reads a file from the disk, so the uploaded file is first copied to a
     * temporary one, which is deleted at the end - also when the import is rejected.
     */
    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    List<StudentResponse> importStudents(@RequestPart("file") MultipartFile file) throws IOException {
        Path uploaded = Files.createTempFile("students", ".csv");
        try {
            file.transferTo(uploaded);
            synchronized (system) {
                return mapper.toResponses(system.importStudentDataFromFile(uploaded.toFile()));
            }
        } finally {
            Files.deleteIfExists(uploaded);
        }
    }
}
