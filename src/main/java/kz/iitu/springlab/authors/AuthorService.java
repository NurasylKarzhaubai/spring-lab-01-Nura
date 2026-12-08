package kz.iitu.springlab.authors;

import kz.iitu.springlab.catalog.BookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Lab 12, individual variant 3: the class under unit test. */
@Service
public class AuthorService {

    static final String DEFAULT_COUNTRY = "KZ";

    private final AuthorRepository authors;
    private final BookRepository books;

    public AuthorService(AuthorRepository authors, BookRepository books) {
        this.authors = authors;
        this.books = books;
    }

    @Transactional(readOnly = true)
    public Author byId(long id) {
        return authors.findById(id).orElseThrow(() -> new AuthorNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Author> byCountry(String country) {
        return authors.findByCountryOrderByNameAsc(normaliseCountry(country));
    }

    @Transactional
    public Author create(String name, String country) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Author name must not be blank");
        }
        String cleanName = name.trim();
        if (authors.existsByNameIgnoreCase(cleanName)) {
            throw new DuplicateAuthorException(cleanName);
        }
        return authors.save(new Author(cleanName, normaliseCountry(country)));
    }

    /** Variant 3: an author can be deleted only while no book in the catalogue refers to them. */
    @Transactional
    public void delete(long id) {
        Author author = byId(id);
        long bookCount = books.countByAuthor(author.getName());
        if (bookCount > 0) {
            throw new AuthorHasBooksException(author.getName(), bookCount);
        }
        authors.delete(author);
    }

    private static String normaliseCountry(String country) {
        return country == null ? DEFAULT_COUNTRY : country.trim().toUpperCase(Locale.ROOT);
    }
}
