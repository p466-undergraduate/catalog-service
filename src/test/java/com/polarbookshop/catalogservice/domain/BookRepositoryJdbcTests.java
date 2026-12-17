package com.polarbookshop.catalogservice.domain;

import java.util.List;
import java.util.Optional;

import com.polarbookshop.catalogservice.config.DataConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.jdbc.DataJdbcTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJdbcTest
@Import(DataConfig.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)

@ActiveProfiles("integration")
class BookRepositoryJdbcTests {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private JdbcAggregateTemplate jdbcAggregateTemplate;

    @Test
    void findBookByIsbnWhenExisting() {
        var isbn = "1234561237";
        var book = Book.of(isbn, "Title", "Author", 12.90, "Polarsophia");
        jdbcAggregateTemplate.insert(book); // arrange without the repository under test

        Optional<Book> actual = bookRepository.findByIsbn(isbn);

        assertThat(actual).isPresent();
        assertThat(actual.get().isbn()).isEqualTo(isbn);
    }

    @Test
    void findBookByIsbnWhenNotExisting() {
        assertThat(bookRepository.findByIsbn("1234561238")).isEmpty();
    }


    @Test
    void findAllBooks() {
        jdbcAggregateTemplate.insert(Book.of("1234561235", "Title 1", "Author", 12.90, "Polarsophia"));
        jdbcAggregateTemplate.insert(Book.of("1234561236", "Title 2", "Author", 12.90, "Polarsophia"));

        Iterable<Book> actual = bookRepository.findAll();

        assertThat(actual).extracting(Book::isbn).contains("1234561235", "1234561236");
    }

    @Test
    void existsByIsbnWhenExisting() {
        var isbn = "1234561239";
        jdbcAggregateTemplate.insert(Book.of(isbn, "Title", "Author", 12.90, "Polarsophia"));

        assertThat(bookRepository.existsByIsbn(isbn)).isTrue();
    }

    @Test
    void existsByIsbnWhenNotExisting() {
        assertThat(bookRepository.existsByIsbn("1234561240")).isFalse();
    }

    @Test
    void deleteByIsbn() {
        var isbn = "1234561241";
        var persisted = jdbcAggregateTemplate.insert(
                Book.of(isbn, "Title", "Author", 12.90, "Polarsophia"));

        bookRepository.deleteByIsbn(isbn);

        assertThat(jdbcAggregateTemplate.findById(persisted.id(), Book.class)).isNull();
    }

    @Test
    void whenBookSavedThenAuditingFieldsAreSet() {
        var saved = bookRepository.save(
                Book.of("1234561242", "Title", "Author", 12.90, "Polarsophia"));

        assertThat(saved.id()).isNotNull();
        assertThat(saved.createdDate()).isNotNull();
        assertThat(saved.lastModifiedDate()).isNotNull();
    }


    @Test
    void whenPublisherIsMissingThenBookIsStillSaved() {
        var isbn = "1234561243";
        bookRepository.save(Book.of(isbn, "Title", "Author", 12.90, null));

        Optional<Book> actual = bookRepository.findByIsbn(isbn);

        assertThat(actual).isPresent();
        assertThat(actual.get().publisher()).isNull();
    }

    @Test
    void whenPublisherIsDefinedThenItIsStored() {
        var isbn = "1234561244";
        bookRepository.save(Book.of(isbn, "Title", "Author", 12.90, "Polarsophia"));

        Optional<Book> actual = bookRepository.findByIsbn(isbn);

        assertThat(actual).isPresent();
        assertThat(actual.get().publisher()).isEqualTo("Polarsophia");
    }


    @Test
    void findByAuthorReturnsOnlyBooksByThatAuthor() {
        jdbcAggregateTemplate.insert(Book.of("1234561245", "Title 1", "Lyra Silverstar", 9.90, null));
        jdbcAggregateTemplate.insert(Book.of("1234561246", "Title 2", "Lyra Silverstar", 9.90, null));
        jdbcAggregateTemplate.insert(Book.of("1234561247", "Title 3", "Iorek Polarson", 9.90, null));

        List<Book> actual = bookRepository.findByAuthor("Lyra Silverstar");

        assertThat(actual).extracting(Book::isbn)
                .containsExactlyInAnyOrder("1234561245", "1234561246");
    }

    @Test
    void findByAuthorWhenNoneMatchReturnsEmptyList() {
        assertThat(bookRepository.findByAuthor("Unknown Author")).isEmpty();
    }


    @Test
    void whenSavingStaleCopyThenOptimisticLockingFails() {
        var isbn = "1234561248";
        jdbcAggregateTemplate.insert(Book.of(isbn, "Title", "Author", 9.90, "Polarsophia"));
        var firstCopy = bookRepository.findByIsbn(isbn).orElseThrow();
        var staleCopy = bookRepository.findByIsbn(isbn).orElseThrow();

        var updated = bookRepository.save(withPrice(firstCopy, 10.90));

        assertThat(updated.version()).isEqualTo(firstCopy.version() + 1);
        assertThatThrownBy(() -> bookRepository.save(withPrice(staleCopy, 11.90)))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }

    @Test
    void whenCreateBookNotAuthenticatedThenAuditorIsUnknown() {
        var created = bookRepository.save(
                Book.of("1232343456", "Title", "Author", 12.90, "Polarsophia"));

        assertThat(created.createdBy()).isEqualTo("unknown");
        assertThat(created.lastModifiedBy()).isEqualTo("unknown");
    }

    @Test
    @WithMockUser("john") // runs in an authenticated context
    void whenCreateBookAuthenticatedThenAuditMetadata() {
        var created = bookRepository.save(
                Book.of("1232343457", "Title", "Author", 12.90, "Polarsophia"));

        assertThat(created.createdBy()).isEqualTo("john");
        assertThat(created.lastModifiedBy()).isEqualTo("john");
    }

    private static Book withPrice(Book book, Double price) {
        return new Book(book.id(), book.isbn(), book.title(), book.author(), price,
                book.publisher(), book.createdDate(), book.lastModifiedDate(),
                book.createdBy(), book.lastModifiedBy(), book.version());
    }
}
