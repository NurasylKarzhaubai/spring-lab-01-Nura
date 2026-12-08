package kz.iitu.springlab.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record Book(Long id,
                   @NotBlank String title,
                   @NotBlank String author,
                   @Min(1450) @Max(2100) int year) { }
