package patmal.workshops.student.impl.app;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the tester of the course does not check: strict JSON, the exposed Actuator endpoints, and concurrency. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ServerTest {
    @Autowired
    private TestRestTemplate http;

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"name\": 5}                                            | Wrong type of value in the field name",
            "{\"name\": \"x\"} more                                   | The request body is not valid JSON",
            "[]                                                       | The request body does not have the expected structure",
            "{\"name\": \"x\", \"zip\": 1}                            | Unknown field: zip",
    })
    void aBodyThatBreaksTheContractIsRejectedWithAnExplanation(String body, String expectedDetail) {
        assertProblem(400, expectedDetail, send(HttpMethod.POST, "/api/workshops", body));
    }

    @Test
    void aWorkshopIdMustBeAWholeNumberAndNotText() {
        for (String id : List.of("\"1\"", "1.5")) {
            assertProblem(400, "Wrong type of value in the field workshopId", send(HttpMethod.POST, "/api/teams",
                    "{\"name\": \"T\", \"workshopId\": " + id + ", \"studentIds\": []}"));
        }
    }

    /** A request that is wrong in two ways: a wrong request (400) is reported before an unknown id (404). */
    @Test
    void theSameStudentTwiceIsReportedBeforeAnUnknownWorkshop() {
        String team = "{\"name\": \"T\", \"workshopId\": 999999, \"studentIds\": [\"x\", \"x\"]}";
        assertEquals(400, send(HttpMethod.POST, "/api/teams", team).getStatusCode().value());
    }

    @Test
    void aValidationFailureListsEveryWrongField() {
        ResponseEntity<JsonNode> answer = send(HttpMethod.POST, "/api/students", person("bad id", " ", "nope"));

        assertEquals(400, answer.getStatusCode().value());
        List<String> fields = answer.getBody().get("errors").findValuesAsText("field");
        assertEquals(List.of("email", "id", "name"), fields.stream().sorted().toList());
    }

    @Test
    void mistakesThatSpringFindsAreProblemsToo() {
        assertEquals(405, send(HttpMethod.PATCH, "/api/workshops", "{}").getStatusCode().value());
        assertEquals(404, send(HttpMethod.POST, "/api/nothing", "{}").getStatusCode().value());
        assertEquals(400, send(HttpMethod.GET, "/api/workshops/99999999999", null).getStatusCode().value());
    }

    @Test
    void onlyTheRequiredActuatorEndpointsAreExposed() {
        for (String hidden : List.of("/actuator", "/actuator/env", "/actuator/beans", "/actuator/loggers")) {
            assertEquals(404, send(HttpMethod.GET, hidden, null).getStatusCode().value(), hidden);
        }
        String version = send(HttpMethod.GET, "/actuator/info", null).getBody().get("app").get("version").asText();
        assertFalse(version.contains("@"), "Maven replaced the placeholder: " + version);
    }

    /** 40 requests at the same time want the same student. One must win, and all the others must get 409. */
    @Test
    void aStudentCannotEnterTwoTeamsEvenWhenTheRequestsRunTogether() throws Exception {
        send(HttpMethod.POST, "/api/instructors", person("ci", "Dana Levi", "dana@univ.edu"));
        send(HttpMethod.POST, "/api/students", person("cs", "Alice Cohen", "alice@students.edu"));
        int workshop = send(HttpMethod.POST, "/api/workshops", "{\"name\": \"W\"}").getBody().get("id").asInt();
        send(HttpMethod.PUT, "/api/workshops/" + workshop + "/instructor", "{\"instructorId\": \"ci\"}");
        String team = "{\"name\": \"T\", \"workshopId\": " + workshop + ", \"studentIds\": [\"cs\"]}";

        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService threads = Executors.newFixedThreadPool(20)) {
            List<Future<Integer>> answers = new ArrayList<>();
            for (int i = 0; i < 40; i++) {
                answers.add(threads.submit(() -> send(HttpMethod.POST, "/api/teams", team).getStatusCode().value()));
            }
            for (Future<Integer> answer : answers) {
                statuses.add(answer.get());
            }
        }

        assertEquals(1, statuses.stream().filter(status -> status == 201).count());
        assertEquals(39, statuses.stream().filter(status -> status == 409).count());
    }

    private static void assertProblem(int status, String detail, ResponseEntity<JsonNode> answer) {
        assertEquals(status, answer.getStatusCode().value());
        assertTrue(MediaType.APPLICATION_PROBLEM_JSON.isCompatibleWith(answer.getHeaders().getContentType()));
        assertEquals(status, answer.getBody().get("status").asInt());
        assertEquals(detail, answer.getBody().get("detail").asText());
    }

    private static String person(String id, String name, String email) {
        return "{\"id\": \"%s\", \"name\": \"%s\", \"email\": \"%s\"}".formatted(id, name, email);
    }

    private ResponseEntity<JsonNode> send(HttpMethod method, String path, String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }
}
