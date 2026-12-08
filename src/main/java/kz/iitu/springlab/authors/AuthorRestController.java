package kz.iitu.springlab.authors;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/authors")
public class AuthorRestController {

    private final AuthorService service;

    public AuthorRestController(AuthorService service) {
        this.service = service;
    }

    @GetMapping
    public List<Author> byCountry(@RequestParam(defaultValue = "KZ") String country) {
        return service.byCountry(country);
    }

    @GetMapping("/{id}")
    public Author byId(@PathVariable long id) {
        return service.byId(id);
    }

    @PostMapping
    public ResponseEntity<Author> create(@Valid @RequestBody AuthorRequest request) {
        Author saved = service.create(request.name(), request.country());
        return ResponseEntity.created(URI.create("/api/authors/" + saved.getId())).body(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
