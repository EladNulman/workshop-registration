package patmal.workshops.student.impl.app;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Runs the tester of the course as a part of the build. The test starts the real server on a free port (so it does
 * not matter whether 8080 is taken), and the tester runs in a process of its own and talks to it over HTTP.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CourseTesterTest {
    /** Maven runs the tests of a module in the folder of the module. */
    private static final Path TESTER = Path.of("..", "libs", "workshop-tester-4.0.jar");

    @LocalServerPort
    private int port;

    @Test
    void theTesterOfTheCoursePasses() throws IOException, InterruptedException {
        assumeTrue(Files.exists(TESTER), "the tester jar is missing");

        Process tester = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dstdout.encoding=UTF-8", "-jar", TESTER.toString(), "http://localhost:" + port)
                .redirectErrorStream(true).start();
        String report = new String(tester.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertEquals(0, tester.waitFor(), report); // when it fails, the message is the whole report
    }
}
