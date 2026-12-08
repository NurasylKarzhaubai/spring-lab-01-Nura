package kz.iitu.springlab.web;

import kz.iitu.springlab.authors.AuthorHasBooksException;
import kz.iitu.springlab.authors.AuthorNotFoundException;
import kz.iitu.springlab.authors.AuthorRestController;
import kz.iitu.springlab.authors.DuplicateAuthorException;
import kz.iitu.springlab.catalog.BookNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.TreeMap;

/** Turns the API's exceptions into RFC 9457 problem details (application/problem+json). */
@RestControllerAdvice(assignableTypes = {BookRestController.class, AuthorRestController.class})
public class ApiExceptionHandler {

    @ExceptionHandler(BookNotFoundException.class)
    public ProblemDetail bookNotFound(BookNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Book not found", ex.getMessage());
    }

    @ExceptionHandler(AuthorNotFoundException.class)
    public ProblemDetail authorNotFound(AuthorNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Author not found", ex.getMessage());
    }

    @ExceptionHandler({AuthorHasBooksException.class, DuplicateAuthorException.class})
    public ProblemDetail conflict(RuntimeException ex) {
        return problem(HttpStatus.CONFLICT, "Conflict", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidBody(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new TreeMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid request body",
                "The request body has " + errors.size() + " invalid field(s)");
        problem.setProperty("errors", errors);
        return problem;
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
