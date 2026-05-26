package com.sverdlov.library.LibraryProjectUsingSpring;

import com.sverdlov.library.LibraryProjectUsingSpring.models.Book;
import com.sverdlov.library.LibraryProjectUsingSpring.models.Person;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.BookRepository;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.PersonRepository;
import com.sverdlov.library.LibraryProjectUsingSpring.services.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class BookServiceTest {

    @Autowired
    private BookService bookService;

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
    void findById_shouldReturnNull_whenBookDoesNotExist() {
        assertThat(bookService.findById(999_999)).isNull();
    }

    @Test
    void findPersonById_shouldReturnNull_whenBookHasNoOwner() {
        Book book = bookRepository.save(buildBook("Clean Code", "Robert Martin", 2008));

        assertThat(bookService.findPersonById(book.getId())).isNull();
    }

    @Test
    void findAll_shouldReturnBooksSortedByYear_whenRequested() {
        bookRepository.save(buildBook("Book A", "Author A", 2005));
        bookRepository.save(buildBook("Book B", "Author B", 1999));
        bookRepository.save(buildBook("Book C", "Author C", 2015));

        List<Book> books = bookService.findAll(true);

        assertThat(books).isNotEmpty();
        assertThat(isSortedByYear(books)).isTrue();
    }

    @Test
    void findByTitle_shouldFindBook_caseInsensitiveAndPartialMatch() {
        bookRepository.save(buildBook("Clean Code", "Robert Martin", 2008));

        Optional<Book> found = bookService.findByTitle("clean");

        assertThat(found).isPresent();
        assertThat(found.get().getTitle()).isEqualTo("Clean Code");
    }

    @Test
    void findByTitle_shouldReturnEmpty_whenQuestionIsNull() {
        assertThat(bookService.findByTitle(null)).isEmpty();
    }

    @Test
    void getBooksByPage_shouldReturnRequestedPage() {
        bookRepository.save(buildBook("Book 1", "Author 1", 1990));
        bookRepository.save(buildBook("Book 2", "Author 2", 2000));
        bookRepository.save(buildBook("Book 3", "Author 3", 2010));
        bookRepository.save(buildBook("Book 4", "Author 4", 2020));

        Page<Book> page = bookService.getBooksByPage(0, 2, true);

        assertThat(page.getNumber()).isEqualTo(0);
        assertThat(page.getSize()).isEqualTo(2);
        assertThat(page.getContent()).isNotEmpty();
        assertThat(page.getContent().size()).isLessThanOrEqualTo(2);
        assertThat(isSortedByYear(page.getContent())).isTrue();
    }

    @Test
    void save_update_assign_and_release_shouldWorkTogether() {
        Person person = personRepository.save(buildPerson("Fedor Dostoevsky", 1821));
        Book book = bookRepository.save(buildBook("Old Title", "Old Author", 2001));

        book.setTitle("New Title");
        book.setAuthor("New Author");
        book.setYearOfProduction(2020);
        bookService.update(book.getId(), book);

        Book updated = bookService.findById(book.getId());
        assertThat(updated.getTitle()).isEqualTo("New Title");
        assertThat(updated.getAuthor()).isEqualTo("New Author");
        assertThat(updated.getYearOfProduction()).isEqualTo(2020);

        bookService.findByIdAndAssign(book.getId(), person);
        Book assigned = bookService.findById(book.getId());

        assertThat(assigned.getOwner()).isNotNull();
        assertThat(assigned.getOwner().getId()).isEqualTo(person.getId());
        assertThat(assigned.getCreatedAt()).isNotNull();

        bookService.findByIdAndRelease(book.getId());
        Book released = bookService.findById(book.getId());

        assertThat(released.getOwner()).isNull();
        assertThat(released.getCreatedAt()).isNull();
    }
}