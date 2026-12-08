package kz.iitu.springlab.authors;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuthorRepository extends JpaRepository<Author, Long> {

    /** Derived query: WHERE country = ? ORDER BY name ASC */
    List<Author> findByCountryOrderByNameAsc(String country);

    /** Derived query: WHERE upper(name) = upper(?) */
    boolean existsByNameIgnoreCase(String name);
}
