package com.sverdlov.library.LibraryProjectUsingSpring.controllers;

import com.sverdlov.library.LibraryProjectUsingSpring.models.Book;
import com.sverdlov.library.LibraryProjectUsingSpring.models.Person;
import com.sverdlov.library.LibraryProjectUsingSpring.services.BookService;
import com.sverdlov.library.LibraryProjectUsingSpring.services.PersonService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@Controller
@RequestMapping("/books")
public class BookController {
    private final BookService bookService;
    private final PersonService personService;

    @Autowired
    public BookController(BookService bookService, PersonService personService) {
        this.bookService = bookService;
        this.personService = personService;
    }


    @GetMapping()
    public String index(@RequestParam(value = "page") Optional<Integer> page
            , @RequestParam(value = "books_per_page") Optional<Integer> booksPerPage
            , @RequestParam(value = "sort_by_year", required = false) boolean sortByYear
            , Model model) {

        if (page.isPresent() && booksPerPage.isPresent()) {
            Page<Book> bookPage = bookService.getBooksByPage(page.get(), booksPerPage.get(), sortByYear);

            /*model.addAttribute("books", bookPage.getContent());
            model.addAttribute("totalPages", bookPage.getTotalPages());//кол-во страниц
            model.addAttribute("currentPage", bookPage.getNumber());//индекс текущей страницы*/
            model.addAttribute("page", bookPage);
        } else {
            model.addAttribute("books", bookService.findAll(sortByYear));
        }

        return "book/index";
    }

    @GetMapping("/new")
    public String newBook(@ModelAttribute("books") Book book) {
        return "book/new";
    }

    @PostMapping()
    public String saveBook(@ModelAttribute("books") @Valid Book book, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "book/new";
        }

        bookService.save(book);
        return "redirect:/books";
    }

    @GetMapping("/{id}")
    public String showBook(@PathVariable("id") int id, Model model,
                           @ModelAttribute("person") Person person) {
        model.addAttribute("books", bookService.findById(id));

        Person bookOwner = bookService.findPersonById(id);

        if (bookOwner != null) {
            model.addAttribute("owner", bookOwner);
        } else {
            model.addAttribute("people", personService.findAll());
        }

        return "book/show";
    }

    @GetMapping("/search")
    public String searchBook(@RequestParam(value = "q", required = false) String question, Model model) {
        if (question == null || question.isEmpty()) {
            return "book/search";
        }

        Optional<Book> book = bookService.findByTitle(question);

        book.map(Book::getOwner).ifPresent(owner -> model.addAttribute("owner", owner));
        model.addAttribute("response", book);
        //book.ifPresent(val -> model.addAttribute("response", val));//надо было сделать так, но не хочу сейчас view менять

        return "book/search";
    }


    @GetMapping("/{id}/edit")
    public String editBook(@PathVariable("id") int id, Model model) {
        model.addAttribute("books", bookService.findById(id));
        return "book/edit";
    }

    @PatchMapping("/{id}")
    public String updateBook(@PathVariable("id") int id, @ModelAttribute("books") @Valid Book book,
                             BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "book/edit";
        }

        bookService.update(id, book);
        return "redirect:/books";
    }

    @PatchMapping("/{id}/release")
    public String releaseBook(@PathVariable("id") int id) {
        bookService.findByIdAndRelease(id);
        return "redirect:/books/" + id;
    }

    @PatchMapping("{id}/assign")
    public String assignBook(@PathVariable("id") int id, @ModelAttribute("person") Person person) {
        bookService.findByIdAndAssign(id, person);
        return "redirect:/books/" + id;
    }

    @DeleteMapping("/{id}")
    public String deleteBook(@PathVariable("id") int id) {
        bookService.deleteById(id);
        return "redirect:/books";
    }
}
