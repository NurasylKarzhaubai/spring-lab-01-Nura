package kz.iitu.springlab.authors;

public class DuplicateAuthorException extends RuntimeException {
    public DuplicateAuthorException(String name) {
        super("Author '" + name + "' already exists");
    }
}
