package com.sverdlov.library.LibraryProjectUsingSpring;

import com.sverdlov.library.LibraryProjectUsingSpring.models.Book;
import com.sverdlov.library.LibraryProjectUsingSpring.models.Person;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.BookRepository;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.PersonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private PersonRepository personRepository;

    private Book buildBook(String title, String author, int year) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setYearOfProduction(year);
        return book;
    }

    private Person buildPerson(String fio, int birthday) {
        Person person = new Person();
        person.setFio(fio);
        person.setBirthday(birthday);
        return person;
    }

    private boolean isSortedByYear(List<Book> books) {
        for (int i = 1; i < books.size(); i++) {
            if (books.get(i - 1).getYearOfProduction() > books.get(i).getYearOfProduction()) {
                return false;
            }
        }
        return true;
    }

    @Test
    void index_withoutPaging_shouldRenderBooksList() throws Exception {
        bookRepository.save(buildBook("Clean Code", "Robert Martin", 2008));

        mockMvc.perform(get("/books"))
                .andExpect(status().isOk())
                .andExpect(view().name("book/index"))
                .andExpect(model().attributeExists("books"));
    }

    @Test
    void index_withPagingAndSorting_shouldReturnPageModel() throws Exception {
        bookRepository.save(buildBook("Book 1", "Author 1", 2010));
        bookRepository.save(buildBook("Book 2", "Author 2", 1995));
        bookRepository.save(buildBook("Book 3", "Author 3", 2005));

        var result = mockMvc.perform(get("/books")
                        .param("page", "0")
                        .param("books_per_page", "2")
                        .param("sort_by_year", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("book/index"))
                .andExpect(model().attributeExists("page"))
                .andReturn();

        @SuppressWarnings("unchecked")
        Page<Book> page = (Page<Book>) result.getModelAndView().getModel().get("page");

        assertThat(page.getNumber()).isEqualTo(0);
        assertThat(page.getSize()).isEqualTo(2);
        assertThat(page.getContent()).isNotEmpty();
        assertThat(page.getContent().size()).isLessThanOrEqualTo(2);
        assertThat(isSortedByYear(page.getContent())).isTrue();
    }

    @Test
    void newBook_shouldReturnCreationForm() throws Exception {
        mockMvc.perform(get("/books/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("book/new"))
                .andExpect(model().attributeExists("books"));
    }

    @Test
    void saveBook_shouldRejectInvalidData() throws Exception {
        mockMvc.perform(post("/books")
                        .param("title", "abc")
                        .param("author", "ab")
                        .param("yearOfProduction", "1600"))
                .andExpect(status().isOk())
                .andExpect(view().name("book/new"))
                .andExpect(model().attributeHasFieldErrors("books", "title", "author", "yearOfProduction"));
    }

    @Test
    void saveBook_shouldRedirectAfterSuccess() throws Exception {
        mockMvc.perform(post("/books")
                        .param("title", "Clean Code")
                        .param("author", "Robert Martin")
                        .param("yearOfProduction", "2008"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));
    }

    @Test
    void showBook_withoutOwner_shouldExposePeopleList() throws Exception {
        Book book = bookRepository.save(buildBook("Clean Code", "Robert Martin", 2008));

        mockMvc.perform(get("/books/{id}", book.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("book/show"))
                .andExpect(model().attributeExists("books"))
                .andExpect(model().attributeExists("people"))
                .andExpect(model().attributeDoesNotExist("owner"));
    }

    @Test
    void showBook_withOwner_shouldExposeOwner() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Shipovalov", 1990));
        Book book = buildBook("Clean Architecture", "Robert Martin", 2017);
        book.setOwner(person);
        book.setCreatedAt(new Date());
        book = bookRepository.save(book);

        mockMvc.perform(get("/books/{id}", book.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("book/show"))
                .andExpect(model().attributeExists("books"))
                .andExpect(model().attributeExists("owner"))
                .andExpect(model().attributeDoesNotExist("people"));
    }

    @Test
    void searchBook_shouldFindByTitleAndExposeOwnerIfPresent() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Shipovalov", 1990));
        Book book = buildBook("Refactoring", "Martin Fowler", 1999);
        book.setOwner(person);
        book.setCreatedAt(new Date());
        bookRepository.save(book);

        mockMvc.perform(get("/books/search").param("q", "refactor"))
                .andExpect(status().isOk())
                .andExpect(view().name("book/search"))
                .andExpect(model().attributeExists("response"))
                .andExpect(model().attributeExists("owner"));
    }

    @Test
    void editBook_shouldReturnEditForm() throws Exception {
        Book book = bookRepository.save(buildBook("Clean Code", "Robert Martin", 2008));

        mockMvc.perform(get("/books/{id}/edit", book.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("book/edit"))
                .andExpect(model().attributeExists("books"));
    }

    @Test
    void updateBook_shouldRejectInvalidData() throws Exception {
        Book book = bookRepository.save(buildBook("Clean Code", "Robert Martin", 2008));

        mockMvc.perform(patch("/books/{id}", book.getId())
                        .param("title", "abc")
                        .param("author", "ab")
                        .param("yearOfProduction", "1600"))
                .andExpect(status().isOk())
                .andExpect(view().name("book/edit"))
                .andExpect(model().attributeHasFieldErrors("books", "title", "author", "yearOfProduction"));
    }

    @Test
    void updateBook_shouldRedirectAfterSuccess() throws Exception {
        Book book = bookRepository.save(buildBook("Clean Code", "Robert Martin", 2008));

        mockMvc.perform(patch("/books/{id}", book.getId())
                        .param("title", "Clean Architecture")
                        .param("author", "Robert Martin")
                        .param("yearOfProduction", "2017"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));
    }

    @Test
    void releaseBook_shouldClearOwnerAndCreatedAt() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Shipovalov", 1990));
        Book book = buildBook("Refactoring", "Martin Fowler", 1999);
        book.setOwner(person);
        book.setCreatedAt(new Date());
        book = bookRepository.save(book);

        mockMvc.perform(patch("/books/{id}/release", book.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books/" + book.getId()));

        Book released = bookRepository.findById(book.getId()).orElseThrow();
        assertThat(released.getOwner()).isNull();
        assertThat(released.getCreatedAt()).isNull();
    }

    @Test
    void assignBook_shouldSetOwnerAndCreatedAt() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Shipovalov", 1990));
        Book book = bookRepository.save(buildBook("Refactoring", "Martin Fowler", 1999));

        mockMvc.perform(patch("/books/{id}/assign", book.getId())
                        .param("id", String.valueOf(person.getId()))
                        .param("fio", person.getFio())
                        .param("birthday", String.valueOf(person.getBirthday())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books/" + book.getId()));

        Book assigned = bookRepository.findById(book.getId()).orElseThrow();
        assertThat(assigned.getOwner()).isNotNull();
        assertThat(assigned.getOwner().getId()).isEqualTo(person.getId());
        assertThat(assigned.getCreatedAt()).isNotNull();
    }

    @Test
    void deleteBook_shouldRedirectAndRemoveEntity() throws Exception {
        Book book = bookRepository.save(buildBook("Clean Code", "Robert Martin", 2008));

        mockMvc.perform(delete("/books/{id}", book.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"));

        assertThat(bookRepository.findById(book.getId())).isEmpty();
    }
}