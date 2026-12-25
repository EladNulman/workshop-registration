package patmal.workshops.student.impl.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Sends requests to the server, and prints every request and its answer. JSON is written and read by Jackson. */
class ServerClient {
    /** @param body the JSON of the answer (a "missing" node when the answer has no body) */
    record Answer(int status, JsonNode body) {
    }

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String serverUrl;

    ServerClient(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    Answer get(String path) throws IOException, InterruptedException {
        return send("GET", path, null);
    }

    Answer post(String path, Object body) throws IOException, InterruptedException {
        return send("POST", path, body);
    }

    Answer put(String path, Object body) throws IOException, InterruptedException {
        return send("PUT", path, body);
    }

    Answer delete(String path) throws IOException, InterruptedException {
        return send("DELETE", path, null);
    }

    /** @param body any object that Jackson can write as JSON, or {@code null} for a request without a body */
    private Answer send(String method, String path, Object body) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(serverUrl + path)).timeout(Duration.ofSeconds(10));
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
            System.out.println("  --> " + method + " " + path);
        } else {
            String json = mapper.writeValueAsString(body);
            request.method(method, HttpRequest.BodyPublishers.ofString(json)).header("Content-Type", "application/json");
            System.out.println("  --> " + method + " " + path + "  " + json);
        }

        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        System.out.println("  <-- " + response.statusCode() + "  " + response.body());
        return new Answer(response.statusCode(), mapper.readTree(response.body()));
    }
}
