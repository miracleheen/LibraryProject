package com.sverdlov.library.LibraryProjectUsingSpring;

import com.sverdlov.library.LibraryProjectUsingSpring.models.Book;
import com.sverdlov.library.LibraryProjectUsingSpring.models.Person;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.BookRepository;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.PersonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.junit.jupiter.api.Test;

import java.util.Date;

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
class PersonControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private BookRepository bookRepository;

    private Person buildPerson(String fio, int birthday) {
        Person person = new Person();
        person.setFio(fio);
        person.setBirthday(birthday);
        return person;
    }

    private Book buildBook(String title, String author, int year) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setYearOfProduction(year);
        return book;
    }

    @Test
    void index_shouldRenderPeopleList() throws Exception {
        personRepository.save(buildPerson("Ivan Ivanov", 1990));

        mockMvc.perform(get("/people"))
                .andExpect(status().isOk())
                .andExpect(view().name("people/index"))
                .andExpect(model().attributeExists("people"));
    }

    @Test
    void newPerson_shouldReturnCreationForm() throws Exception {
        mockMvc.perform(get("/people/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("people/new"))
                .andExpect(model().attributeExists("person"));
    }

    @Test
    void savePerson_shouldRejectInvalidData() throws Exception {
        mockMvc.perform(post("/people")
                        .param("fio", "")
                        .param("birthday", "-1"))
                .andExpect(status().isOk())
                .andExpect(view().name("people/new"))
                .andExpect(model().attributeHasFieldErrors("person", "fio", "birthday"));
    }

    @Test
    void savePerson_shouldRedirectAfterSuccess() throws Exception {
        mockMvc.perform(post("/people")
                        .param("fio", "Ivan Ivanov")
                        .param("birthday", "1990"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/people"));
    }

    @Test
    void showPerson_shouldReturnPersonWithBooks() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Ivanov", 1990));

        Book first = buildBook("Book 1", "Author 1", 2001);
        first.setOwner(person);
        first.setCreatedAt(new Date());
        bookRepository.save(first);

        Book second = buildBook("Book 2", "Author 2", 2002);
        second.setOwner(person);
        second.setCreatedAt(new Date());
        bookRepository.save(second);

        mockMvc.perform(get("/people/{id}", person.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("people/show"))
                .andExpect(model().attributeExists("person"))
                .andExpect(model().attribute("books", hasSize(2)));
    }

    @Test
    void editPerson_shouldReturnEditForm() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Ivanov", 1990));

        mockMvc.perform(get("/people/{id}/edit", person.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("people/edit"))
                .andExpect(model().attributeExists("person"));
    }

    @Test
    void updatePerson_shouldRejectInvalidData() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Ivanov", 1990));

        mockMvc.perform(patch("/people/{id}", person.getId())
                        .param("fio", "")
                        .param("birthday", "-1"))
                .andExpect(status().isOk())
                .andExpect(view().name("people/edit"))
                .andExpect(model().attributeHasFieldErrors("person", "fio", "birthday"));
    }

    @Test
    void updatePerson_shouldRedirectAfterSuccess() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Ivanov", 1990));

        mockMvc.perform(patch("/people/{id}", person.getId())
                        .param("fio", "Petr Petrov")
                        .param("birthday", "1985"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/people"));
    }

    @Test
    void deletePerson_shouldRedirectAndRemoveEntity() throws Exception {
        Person person = personRepository.save(buildPerson("Ivan Ivanov", 1990));

        mockMvc.perform(delete("/people/{id}", person.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/people"));

        assertThat(personRepository.findById(person.getId())).isEmpty();
    }
}