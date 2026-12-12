package com.bookstore.controller;

import com.bookstore.repository.TikiBookRepository;
import com.bookstore.repository.BookRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class TikiCatalogController {
    private final TikiBookRepository books;
    private final BookRepository storeBooks;
    public TikiCatalogController(TikiBookRepository books, BookRepository storeBooks) { this.books = books; this.storeBooks = storeBooks; }

    @GetMapping("/tiki-books")
    public String list(Model model) {
        return "redirect:/books";
    }

    @GetMapping("/tiki-books/{id}")
    public String detail(@PathVariable Long id, Model model) {
        var book = books.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sách Tiki: " + id));
        return books.findById(id).flatMap(source -> storeBooks.findByTikiProductId(source.getTikiProductId()))
                .map(storeBook -> "redirect:/books/" + storeBook.getId())
                .orElse("redirect:/books");
    }
}
