package patmal.workshops.student.impl.app.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/** The answer that all the POST entry points share. */
final class Responses {
    private Responses() {
    }

    /** 201 Created, with the address of the new object in the Location header: the address of the request + /id. */
    static <T> ResponseEntity<T> created(Object id, T body) {
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(location).body(body);
    }
}
