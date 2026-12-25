package patmal.workshops.student.impl.app.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import patmal.workshops.api.logic.WorkshopSystem;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * /api/export: the three export documents of the Java API. The API writes a document to a file, so it is written to
 * a temporary file, and the content of the file (which is already JSON, in UTF-8) is the body of the answer.
 */
@RestController
@RequestMapping(path = "/api/export", produces = MediaType.APPLICATION_JSON_VALUE)
class ExportController {
    private final WorkshopSystem system;

    @Autowired
    ExportController(WorkshopSystem system) {
        this.system = system;
    }

    @GetMapping("/instructors")
    byte[] instructors() throws IOException {
        return export(system::exportInstructorsDataToJson);
    }

    @GetMapping("/students")
    byte[] students() throws IOException {
        return export(system::exportStudentsDataToJson);
    }

    @GetMapping("/teams")
    byte[] teams() throws IOException {
        return export(system::exportTeamsDataToJson);
    }

    /** Every request has a file of its own, so two exports at the same time do not disturb each other. */
    private static byte[] export(Consumer<File> exportOperation) throws IOException {
        Path file = Files.createTempFile("export", ".json");
        try {
            exportOperation.accept(file.toFile());
            return Files.readAllBytes(file);
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
