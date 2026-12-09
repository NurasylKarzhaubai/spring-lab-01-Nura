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
    public List<AuthorDto> byCountry(@RequestParam(defaultValue = "KZ") String country) {
        return service.byCountry(country).stream().map(AuthorDto::from).toList();
    }

    @GetMapping("/{id}")
    public AuthorDto byId(@PathVariable long id) {
        return service.byId(id);
    }

    @PostMapping
    public ResponseEntity<AuthorDto> create(@Valid @RequestBody AuthorRequest request) {
        Author saved = service.create(request.name(), request.country());
        return ResponseEntity.created(URI.create("/api/authors/" + saved.getId())).body(AuthorDto.from(saved));
    }

    /** Lab 13: the update that must evict the cached author. */
    @PutMapping("/{id}")
    public AuthorDto update(@PathVariable long id, @Valid @RequestBody AuthorRequest request) {
        return service.update(id, request.name(), request.country());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
