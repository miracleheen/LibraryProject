package com.sverdlov.library.LibraryProjectUsingSpring.services;

import com.sverdlov.library.LibraryProjectUsingSpring.models.Book;
import com.sverdlov.library.LibraryProjectUsingSpring.models.Person;
import com.sverdlov.library.LibraryProjectUsingSpring.repositories.PersonRepository;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class PersonService {
    private final PersonRepository personRepository;

    public PersonService(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    public List<Person> findAll() {
        return personRepository.findAll();
    }

    @Transactional
    public void save(Person person) {
        personRepository.save(person);
    }

    public Person findById(int id) {
        Optional<Person> personOptional = personRepository.findById(id);
        return personOptional.orElse(null);
    }

    private void checkOverdueBook(List<Book> books){
        long tenDaysInMillis = 10L * 24 * 60 * 60 * 1000;
        long now = System.currentTimeMillis();

        for (Book book : books) {
            boolean overdue = book.getCreatedAt() != null
                    && now - book.getCreatedAt().getTime() > tenDaysInMillis;
            book.setOverdueBook(overdue);
        }
    }

    public List<Book> findBooksByPersonId(int id) {
        Person person = personRepository.findById(id).orElseThrow();
        List<Book> books = person.getBooks();

        if (books == null) {
            return List.of();
        }

        Hibernate.initialize(books);
        checkOverdueBook(books);
        return books;
    }

    @Transactional
    public void deleteById(int id) {
        personRepository.deleteById(id);
    }

    @Transactional
    public void update(int id, Person person) {
        person.setId(id);
        personRepository.save(person);
    }
}
