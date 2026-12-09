package kz.iitu.springlab.authors;

import kz.iitu.springlab.catalog.BookRepository;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Lab 12, variant 3: the class under unit test.
 * Lab 13, variant 3: byId is cached in Caffeine; every write path for an existing id evicts it.
 */
@Service
@CacheConfig(cacheNames = "authors")
public class AuthorService {

    static final String DEFAULT_COUNTRY = "KZ";

    private final AuthorRepository authors;
    private final BookRepository books;

    public AuthorService(AuthorRepository authors, BookRepository books) {
        this.authors = authors;
        this.books = books;
    }

    @Cacheable(key = "#id", unless = "#result == null")
    @Transactional(readOnly = true)
    public AuthorDto byId(long id) {
        return AuthorDto.from(load(id));
    }

    @Transactional(readOnly = true)
    public List<Author> byCountry(String country) {
        return authors.findByCountryOrderByNameAsc(normaliseCountry(country));
    }

    /** A new id cannot be in the cache yet, so create does not need to evict. */
    @Transactional
    public Author create(String name, String country) {
        String cleanName = requireName(name);
        if (authors.existsByNameIgnoreCase(cleanName)) {
            throw new DuplicateAuthorException(cleanName);
        }
        return authors.save(new Author(cleanName, normaliseCountry(country)));
    }

    /** Lab 13: write path 1 - an update evicts the cached copy. */
    @CacheEvict(key = "#id")
    @Transactional
    public AuthorDto update(long id, String name, String country) {
        Author author = load(id);
        String cleanName = requireName(name);
        if (!cleanName.equalsIgnoreCase(author.getName()) && authors.existsByNameIgnoreCase(cleanName)) {
            throw new DuplicateAuthorException(cleanName);
        }
        author.change(cleanName, normaliseCountry(country));
        return AuthorDto.from(author);
    }

    /** Variant 3: an author can be deleted only while no book in the catalogue refers to them. Write path 2. */
    @CacheEvict(key = "#id")
    @Transactional
    public void delete(long id) {
        Author author = load(id);
        long bookCount = books.countByAuthor(author.getName());
        if (bookCount > 0) {
            throw new AuthorHasBooksException(author.getName(), bookCount);
        }
        authors.delete(author);
    }

    private Author load(long id) {
        return authors.findById(id).orElseThrow(() -> new AuthorNotFoundException(id));
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Author name must not be blank");
        }
        return name.trim();
    }

    private static String normaliseCountry(String country) {
        return country == null ? DEFAULT_COUNTRY : country.trim().toUpperCase(Locale.ROOT);
    }
}
