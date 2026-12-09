package kz.iitu.springlab.authors;

import kz.iitu.springlab.catalog.BookRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Task 1 — plain unit tests: JUnit 5 + Mockito + AssertJ, no Spring context.
 * Variant 3: AuthorService; branch "an author with no books is deletable";
 * extra requirement: a @Nested class grouping the failure cases.
 */
@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

    @Mock AuthorRepository authors;
    @Mock BookRepository books;
    @InjectMocks AuthorService service;

    // 1. happy path
    @Test
    void returnsTheAuthorThatTheRepositoryFinds() {
        given(authors.findById(1L)).willReturn(Optional.of(new Author("Joshua Bloch", "US")));

        AuthorDto found = service.byId(1L);     // lab 13: byId now returns the cacheable DTO

        assertThat(found.name()).isEqualTo("Joshua Bloch");
        assertThat(found.country()).isEqualTo("US");
    }

    // 3. interaction check with an ArgumentCaptor
    @Test
    void storesANewAuthorWithATrimmedNameAndAnUpperCaseCountry() {
        given(authors.existsByNameIgnoreCase("Abai Kunanbayuly")).willReturn(false);
        given(authors.save(any(Author.class))).willAnswer(call -> call.getArgument(0));

        service.create("   Abai Kunanbayuly ", " kz");

        var saved = ArgumentCaptor.forClass(Author.class);
        verify(authors).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Abai Kunanbayuly");
        assertThat(saved.getValue().getCountry()).isEqualTo("KZ");
    }

    // 4. the variant branch that is easy to forget: the delete that is ALLOWED
    @Test
    void anAuthorWithNoBooksIsDeletable() {
        Author abai = new Author("Abai Kunanbayuly", "KZ");
        given(authors.findById(4L)).willReturn(Optional.of(abai));
        given(books.countByAuthor("Abai Kunanbayuly")).willReturn(0L);

        service.delete(4L);

        var deleted = ArgumentCaptor.forClass(Author.class);
        verify(authors).delete(deleted.capture());
        assertThat(deleted.getValue()).isSameAs(abai);
    }

    // Task 5: added after the first JaCoCo report showed line 58 of AuthorService yellow
    // ("1 of 2 branches missed"): only the non-null country had ever been passed.
    @Test
    void aNewAuthorWithoutACountryDefaultsToKazakhstan() {
        given(authors.save(any(Author.class))).willAnswer(call -> call.getArgument(0));

        Author saved = service.create("Mukhtar Auezov", null);

        assertThat(saved.getCountry()).isEqualTo("KZ");
    }

    // Lab 13: the new write path
    @Test
    void anUpdateChangesTheNameAndUpperCasesTheCountry() {
        Author bloch = new Author("Joshua Bloch", "US");
        given(authors.findById(1L)).willReturn(Optional.of(bloch));
        given(authors.existsByNameIgnoreCase("J. Bloch")).willReturn(false);

        AuthorDto changed = service.update(1L, " J. Bloch ", "us");

        assertThat(changed.name()).isEqualTo("J. Bloch");
        assertThat(bloch.getCountry()).isEqualTo("US");
    }

    @Nested
    @DisplayName("failure cases")
    class FailureCases {

        // 2. not-found path
        @Test
        void anUnknownIdIsReportedAsNotFound() {
            given(authors.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.byId(99L))
                    .isInstanceOf(AuthorNotFoundException.class)
                    .hasMessage("Author 99 was not found");
        }

        @Test
        void anAuthorWhoStillHasBooksIsNotDeleted() {
            given(authors.findById(1L)).willReturn(Optional.of(new Author("Joshua Bloch", "US")));
            given(books.countByAuthor("Joshua Bloch")).willReturn(1L);

            assertThatThrownBy(() -> service.delete(1L))
                    .isInstanceOf(AuthorHasBooksException.class)
                    .hasMessageContaining("still has 1 book(s)");
            verify(authors, never()).delete(any());
        }

        @Test
        void aSecondAuthorWithTheSameNameIsRejected() {
            given(authors.existsByNameIgnoreCase("Joshua Bloch")).willReturn(true);

            assertThatThrownBy(() -> service.create("Joshua Bloch", "US"))
                    .isInstanceOf(DuplicateAuthorException.class);
            verify(authors, never()).save(any());
        }
    }
}
