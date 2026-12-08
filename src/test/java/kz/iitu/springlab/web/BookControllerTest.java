package kz.iitu.springlab.web;

import kz.iitu.springlab.catalog.Book;
import kz.iitu.springlab.catalog.BookService;
import kz.iitu.springlab.security.CustomAccessDeniedHandler;
import kz.iitu.springlab.security.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Task 2 — web slice for BookRestController (/api/books).
 * Security: our REAL SecurityConfiguration is imported, and requests run as a mock user
 * (@WithMockUser). Security is not switched off, so the tests also prove the access rules.
 */
@WebMvcTest(BookRestController.class)
@Import({SecurityConfiguration.class, CustomAccessDeniedHandler.class})
class BookControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean BookService service;
    // the slice does not scan DatabaseUserDetailsService; HTTP Basic needs some UserDetailsService
    @MockitoBean UserDetailsService userDetailsService;

    @Test
    @WithMockUser(roles = "USER")
    void anExistingBookIsReturnedAsJson() throws Exception {
        given(service.findById(1L)).willReturn(Optional.of(new Book(1L, "Effective Java", "Joshua Bloch", 2018)));

        mockMvc.perform(get("/api/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Effective Java"))
                .andExpect(jsonPath("$.year").value(2018));
    }

    @Test
    @WithMockUser(roles = "USER")
    void aMissingBookBecomes404WithAProblemDetail() throws Exception {
        given(service.findById(7L)).willReturn(Optional.empty());

        mockMvc.perform(get("/api/books/7"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Book not found"))
                .andExpect(jsonPath("$.detail").value("Book 7 was not found"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void anInvalidBookIsRejectedWith400BeforeTheServiceIsCalled() throws Exception {
        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"author\":\"Someone\",\"year\":1200}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.year").exists());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "USER")
    void anOrdinaryUserMayNotCreateBooks() throws Exception {
        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Dune\",\"author\":\"Frank Herbert\",\"year\":1965}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void anAnonymousRequestIsRejectedWith401() throws Exception {
        mockMvc.perform(get("/api/books/1"))
                .andExpect(status().isUnauthorized());
    }
}
