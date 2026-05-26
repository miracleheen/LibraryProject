package com.sverdlov.library.LibraryProjectUsingSpring.services;

import com.sverdlov.library.LibraryProjectUsingSpring.models.Book;
import com.sverdlov.library.LibraryProjectUsingSpring.models.Person;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.BookRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class BookService {
    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public List<Book> findAll(boolean sort_by_year) {
        if (sort_by_year) {
            return bookRepository.findAll(Sort.by("yearOfProduction").ascending());
        } else {
            return bookRepository.findAll();
        }
    }

    public Book findById(int id) {
        return bookRepository.findById(id).orElse(null);
    }

    public Person findPersonById(int id) {
        return bookRepository.findById(id).get().getOwner();
    }

    @Transactional
    public void save(Book book) {
        bookRepository.save(book);
    }

    @Transactional
    public void deleteById(int id) {
        bookRepository.deleteById(id);
    }

    @Transactional
    public void update(int id, Book book) {
        book.setId(id);
        bookRepository.save(book);
    }

    @Transactional
    public void findByIdAndRelease(int id) {
        bookRepository.findById(id).ifPresent(b -> {
            b.setOwner(null);
            b.setCreatedAt(null);
        });
    }

    @Transactional
    public void findByIdAndAssign(int id, Person person) {
        bookRepository.findById(id).ifPresent(b -> {
            b.setOwner(person);
            b.setCreatedAt(new Date());
        });
    }

    public Page<Book> getBooksByPage(Integer page, Integer booksPerPage, boolean sortByYear) {
        Sort sort = sortByYear ? Sort.by("yearOfProduction").ascending() : Sort.unsorted();

        Pageable pageable = PageRequest.of(page, booksPerPage, sort);

        return bookRepository.findAll(pageable);
    }

    public Optional<Book> findByTitle(String question) {
        if (Objects.nonNull(question))
            return bookRepository.findFirstByTitleContainingIgnoreCase(question);

        return Optional.empty();
    }

}
