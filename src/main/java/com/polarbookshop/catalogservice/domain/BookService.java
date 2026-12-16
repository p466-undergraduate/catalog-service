package com.polarbookshop.catalogservice.domain;

import org.springframework.stereotype.Service;

@Service
public class BookService {

    private final BookRepository bookRepository;

    // Constructor injection: the dependency is required, final, and never null.
    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public Iterable<Book> viewBookList() {
        return bookRepository.findAll();
    }

    public Iterable<Book> viewBooksByAuthor(String author) {
        return bookRepository.findByAuthor(author);
    }

    public Book viewBookDetails(String isbn) {
        return bookRepository.findByIsbn(isbn)
                .orElseThrow(() -> new BookNotFoundException(isbn));
    }

    public Book addBookToCatalog(Book book) {
        if (bookRepository.existsByIsbn(book.isbn())) {
            throw new BookAlreadyExistsException(book.isbn());
        }
        return bookRepository.save(book);
    }

    public void removeBookFromCatalog(String isbn) {
        bookRepository.deleteByIsbn(isbn);
    }

    public Book editBookDetails(String isbn, Book book) {
        return bookRepository.findByIsbn(isbn)
                .map(existing -> {
                    var updated = new Book(
                            existing.id(),               // same row
                            existing.isbn(),             // identifier never changes
                            book.title(),
                            book.author(),
                            book.price(),
                            book.publisher(),
                            existing.createdDate(),      // keep original creation date
                            existing.lastModifiedDate(), // refreshed by Spring Data on save
                            existing.createdBy(),        // keep original author
                            existing.lastModifiedBy(),   // refreshed by Spring Data on save
                            existing.version());         // checked and incremented on save
                    return bookRepository.save(updated);
                })
                .orElseGet(() -> addBookToCatalog(book));
    }
}
