package com.sverdlov.library.LibraryProjectUsingSpring;

import com.sverdlov.library.LibraryProjectUsingSpring.models.Book;
import com.sverdlov.library.LibraryProjectUsingSpring.models.Person;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.BookRepository;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.PersonRepository;
import com.sverdlov.library.LibraryProjectUsingSpring.services.PersonService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class PersonServiceTest {

    @Autowired
    private PersonService personService;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private EntityManager entityManager;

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
    void findById_shouldReturnNull_whenPersonDoesNotExist() {
        assertThat(personService.findById(999_999)).isNull();
    }

    @Test
    void save_update_and_delete_shouldWork() {
        Person person = personRepository.save(buildPerson("Ivan Shipovalov", 1990));

        Person loaded = personService.findById(person.getId());
        assertThat(loaded).isNotNull();
        assertThat(loaded.getFio()).isEqualTo("Ivan Shipovalov");

        loaded.setFio("Petr Petrov");
        loaded.setBirthday(1985);
        personService.update(loaded.getId(), loaded);

        Person updated = personService.findById(person.getId());
        assertThat(updated.getFio()).isEqualTo("Petr Petrov");
        assertThat(updated.getBirthday()).isEqualTo(1985);

        personService.deleteById(person.getId());
        assertThat(personService.findById(person.getId())).isNull();
    }

    @Test
    void findBooksByPersonId_shouldMarkOverdueBooks() {
        Person person = personRepository.save(buildPerson("Ivan Shipovalov", 1990));

        Book overdueBook = buildBook("Old Book", "Author 1", 2000);
        overdueBook.setOwner(person);
        overdueBook.setCreatedAt(Date.from(Instant.now().minus(11, ChronoUnit.DAYS)));
        bookRepository.save(overdueBook);

        Book freshBook = buildBook("New Book", "Author 2", 2001);
        freshBook.setOwner(person);
        freshBook.setCreatedAt(Date.from(Instant.now().minus(2, ChronoUnit.DAYS)));
        bookRepository.save(freshBook);

        entityManager.flush();
        entityManager.clear();

        List<Book> books = personService.findBooksByPersonId(person.getId());

        assertThat(books).hasSize(2);

        Book loadedOverdue = books.stream()
                .filter(b -> "Old Book".equals(b.getTitle()))
                .findFirst()
                .orElseThrow();

        Book loadedFresh = books.stream()
                .filter(b -> "New Book".equals(b.getTitle()))
                .findFirst()
                .orElseThrow();

        assertThat(loadedOverdue.isOverdueBook()).isTrue();
        assertThat(loadedFresh.isOverdueBook()).isFalse();
    }
}