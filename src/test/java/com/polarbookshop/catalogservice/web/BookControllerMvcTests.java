package com.polarbookshop.catalogservice.web;

import java.util.List;

import com.polarbookshop.catalogservice.config.SecurityConfig;
import com.polarbookshop.catalogservice.domain.Book;
import com.polarbookshop.catalogservice.domain.BookAlreadyExistsException;
import com.polarbookshop.catalogservice.domain.BookNotFoundException;
import com.polarbookshop.catalogservice.domain.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookController.class)
@Import(SecurityConfig.class)
class BookControllerMvcTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    @MockitoBean
    private JwtDecoder jwtDecoder; // so that no Keycloak is needed

    @Test
    void whenGetBookNotExistingThenShouldReturn404() throws Exception {
        String isbn = "7373731394";
        given(bookService.viewBookDetails(isbn))
                .willThrow(BookNotFoundException.class);

        mockMvc.perform(get("/books/" + isbn))
                .andExpect(status().isNotFound());
    }

    // my tests

    @Test
    void whenPostBookAlreadyExistingThenShouldReturn422() throws Exception {
        String isbn = "1234567890";
        given(bookService.addBookToCatalog(any(Book.class)))
                .willThrow(new BookAlreadyExistsException(isbn));

        mockMvc.perform(post("/books")
                        .with(tokenWithRole("employee"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "isbn": "1234567890",
                                    "title": "Title",
                                    "author": "Author",
                                    "price": 9.90
                                }
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void whenPostInvalidBookThenShouldReturn400() throws Exception {
        mockMvc.perform(post("/books")
                        .with(tokenWithRole("employee"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "isbn": "123ABC456Z",
                                    "title": "",
                                    "author": "Author",
                                    "price": 9.90
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.isbn").value("The ISBN format must be valid."))
                .andExpect(jsonPath("$.title").value("The book title must be defined."));

        // Validation fails before the controller runs, so the service is never called.
        then(bookService).should(never()).addBookToCatalog(any(Book.class));
    }

    @Test
    void whenGetBooksByAuthorThenOnlyThatAuthorsBooksAreReturned() throws Exception {
        given(bookService.viewBooksByAuthor("Lyra Silverstar"))
                .willReturn(List.of(
                        Book.of("1234567891", "Northern Lights", "Lyra Silverstar", 9.90, "Polarsophia")));

        mockMvc.perform(get("/books").param("author", "Lyra Silverstar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].author").value("Lyra Silverstar"));

        then(bookService).should(never()).viewBookList();
    }

    @Test
    void whenDeleteBookWithEmployeeRoleThen204() throws Exception {
        mockMvc.perform(delete("/books/7373731394").with(tokenWithRole("employee")))
                .andExpect(status().isNoContent());
    }

    @Test
    void whenDeleteBookWithCustomerRoleThen403() throws Exception {
        mockMvc.perform(delete("/books/7373731394").with(tokenWithRole("customer")))
                .andExpect(status().isForbidden());
    }

    @Test
    void whenDeleteBookNotAuthenticatedThen401() throws Exception {
        mockMvc.perform(delete("/books/7373731394"))
                .andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor tokenWithRole(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
