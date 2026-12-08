package kz.iitu.springlab.authors;

public class AuthorNotFoundException extends RuntimeException {
    public AuthorNotFoundException(long id) {
        super("Author " + id + " was not found");
    }
}
