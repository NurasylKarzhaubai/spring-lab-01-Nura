package kz.iitu.springlab.authors;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthorRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(min = 2, max = 2) String country) { }
