package patmal.workshops.student.impl.client;

import com.fasterxml.jackson.databind.JsonNode;
import patmal.workshops.student.impl.client.ServerClient.Answer;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * A program that uses the workshop server from code, only over HTTP. Start the server first, and then:
 * <pre>
 * java -jar client/target/workshop-client.jar                          talks to http://localhost:8080
 * java -jar client/target/workshop-client.jar http://localhost:9090    talks to another address
 * </pre>
 */
public class Main {
    private final ServerClient server;
    /** Makes the ids of every run different, so the program can run again and again on the same server. */
    private final String run = Long.toString(System.currentTimeMillis(), 36);

    private Main(ServerClient server) {
        this.server = server;
    }

    public static void main(String[] args) throws InterruptedException {
        String url = args.length > 0 ? args[0] : "http://localhost:8080";
        try {
            new Main(new ServerClient(url)).runScenario();
        } catch (IOException e) {
            System.err.println("Cannot talk to the server at " + url + " - is it running? (" + e + ")");
            System.exit(2);
        } catch (IllegalStateException e) {
            System.err.println("FAILED: " + e.getMessage());
            System.exit(1);
        }
    }

    private void runScenario() throws IOException, InterruptedException {
        String instructor = "i-" + run;
        String alice = "alice-" + run;
        String bob = "bob-" + run;
        String carol = "carol-" + run;

        step("Create an instructor, two workshops and three students");
        expect(201, server.post("/api/instructors", person(instructor, "Dana Levi", "dana.levi@univ.edu")));
        int java = expect(201, server.post("/api/workshops",
                Map.of("name", "Java Workshop", "description", "Object oriented programming with Java"))).get("id").asInt();
        int web = expect(201, server.post("/api/workshops", Map.of("name", "Web Workshop"))).get("id").asInt();
        expect(201, server.post("/api/students", person(alice, "Alice Cohen", "alice@students.edu")));
        expect(201, server.post("/api/students", person(bob, "Bob Friedman", "bob@students.edu")));
        expect(201, server.post("/api/students", person(carol, "Carol Dayan", "carol@students.edu")));

        step("Make the instructor the teacher of both workshops");
        expect(200, server.put("/api/workshops/" + java + "/instructor", Map.of("instructorId", instructor)));
        expect(200, server.put("/api/workshops/" + web + "/instructor", Map.of("instructorId", instructor)));

        step("Create a team of two students in the first workshop");
        int team = expect(201, server.post("/api/teams",
                Map.of("name", "Alpha", "workshopId", java, "studentIds", List.of(alice, bob)))).get("id").asInt();

        step("Set the preferences of the third student, and list the students that are interested in a workshop");
        expect(200, server.put("/api/students/" + carol + "/preferences", Map.of("workshopIds", List.of(java, web))));
        expect(200, server.get("/api/workshops/" + web + "/interested-students"));

        step("Read the team, a student, and the free students");
        expect(200, server.get("/api/teams/" + team));
        expect(200, server.get("/api/students/" + alice));
        expect(200, server.get("/api/students?free=true"));

        step("Provoke an error: a second team with a student that is already in a team");
        JsonNode problem = expect(409, server.post("/api/teams",
                Map.of("name", "Beta", "workshopId", web, "studentIds", List.of(carol, alice))));
        System.out.println("  The server refused. Status: " + problem.get("status").asInt()
                + ", detail: " + problem.get("detail").asText());

        step("Delete the team, and see that its students are free");
        expect(204, server.delete("/api/teams/" + team));
        for (String student : List.of(alice, bob)) {
            boolean free = expect(200, server.get("/api/students/" + student)).get("teamId").isNull();
            System.out.println("  " + student + " is free: " + free);
            if (!free) {
                throw new IllegalStateException(student + " should be free after the team was deleted");
            }
        }
        System.out.println("\nDone.");
    }

    private static Map<String, String> person(String id, String name, String email) {
        return Map.of("id", id, "name", name, "email", email);
    }

    private static void step(String title) {
        System.out.println("\n" + title);
    }

    /** Stops the scenario when the server answers with another status than the expected one. */
    private static JsonNode expect(int status, Answer answer) {
        if (answer.status() != status) {
            throw new IllegalStateException("expected status " + status + " but got " + answer.status());
        }
        return answer.body();
    }
}
