package kz.iitu.springlab.authors;

import java.io.Serializable;

/**
 * Lab 13: what goes into the cache. A plain immutable record, not the JPA entity:
 * no Hibernate proxy, no lazy fields, no persistence context behind it.
 */
public record AuthorDto(Long id, String name, String country) implements Serializable {

    static AuthorDto from(Author author) {
        return new AuthorDto(author.getId(), author.getName(), author.getCountry());
    }
}
