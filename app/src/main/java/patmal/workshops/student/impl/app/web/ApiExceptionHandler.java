package patmal.workshops.student.impl.app.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import patmal.workshops.student.impl.logic.ConflictException;
import patmal.workshops.student.impl.logic.InvalidRequestException;
import patmal.workshops.student.impl.logic.NotFoundException;
import patmal.workshops.student.impl.logic.RuleViolationException;

import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The one place that turns exceptions into answers. Every answer is a {@link ProblemDetail}, which Spring writes as
 * application/problem+json.
 * <p>
 * The parent class already handles the exceptions that Spring MVC throws by itself (an unknown path, a wrong method,
 * a value of a wrong type in the path...). Two of them are overridden here, to tell the caller more.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOGGER = LogManager.getLogger(ApiExceptionHandler.class);

    /** One entry of the "errors" array of a validation failure. */
    record FieldProblem(String field, String message) {
    }

    // ---------------------------------------------------------------- the failures of our logic

    @ExceptionHandler
    ProblemDetail handle(InvalidRequestException e) {
        return problem(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handle(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handle(ConflictException e) {
        return problem(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handle(RuleViolationException e) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
    }

    /** An uploaded file that is not UTF-8 text is the caller's mistake. Any other file problem is ours. */
    @ExceptionHandler
    ProblemDetail handle(UncheckedIOException e) {
        if (e.getCause() instanceof CharacterCodingException) {
            return problem(HttpStatus.BAD_REQUEST, "The file is not UTF-8 text");
        }
        return handleUnexpected(e);
    }

    /** A bug, or a problem of the server. The details go to the log and not to the caller. */
    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception e) {
        LOGGER.error("Unexpected failure", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "The server failed to handle the request");
    }

    private static ProblemDetail problem(HttpStatus status, String detail) {
        LOGGER.debug("Answering {}: {}", status, detail);
        return ProblemDetail.forStatusAndDetail(status, detail); // the title is the name of the status
    }

    // ---------------------------------------------------------------- failures that Spring MVC finds

    /** A DTO that breaks its annotations (@Valid): the answer lists every wrong field. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        List<FieldProblem> errors = e.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldProblem(error.getField(), error.getDefaultMessage()))
                .toList();
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid request: " + errors.stream()
                .map(error -> error.field() + " " + error.message()).collect(Collectors.joining(", ")));
        problem.setProperty("errors", errors);
        return handleExceptionInternal(e, problem, headers, status, request);
    }

    /** A body that Jackson cannot turn into the DTO. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        String detail = switch (e.getCause()) {
            case UnrecognizedPropertyException unknown -> "Unknown field: " + unknown.getPropertyName();
            case MismatchedInputException mismatch when !mismatch.getPath().isEmpty() ->
                    "Wrong type of value in the field " + pathOf(mismatch);
            case MismatchedInputException _ -> "The request body does not have the expected structure";
            case JsonProcessingException _ -> "The request body is not valid JSON";
            case null, default -> "The request body is missing or cannot be read";
        };
        return handleExceptionInternal(e, problem(HttpStatus.BAD_REQUEST, detail), headers, status, request);
    }

    /** Where in the body the problem is, for example {@code studentIds[1]}. */
    private static String pathOf(JsonMappingException e) {
        StringBuilder path = new StringBuilder();
        for (JsonMappingException.Reference step : e.getPath()) {
            if (step.getFieldName() == null) {
                path.append('[').append(step.getIndex()).append(']');
            } else {
                path.append(path.isEmpty() ? "" : ".").append(step.getFieldName());
            }
        }
        return path.toString();
    }
}
