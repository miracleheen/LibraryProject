package com.sverdlov.library.LibraryProjectUsingSpring.repositories;

import com.sverdlov.library.LibraryProjectUsingSpring.models.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BookRepository extends JpaRepository<Book, Integer> {
    Optional<Book> findFirstByTitleContainingIgnoreCase(String question);
}
