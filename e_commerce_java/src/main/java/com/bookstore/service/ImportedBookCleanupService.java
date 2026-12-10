package com.bookstore.service;

import com.bookstore.model.Category;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportedBookCleanupService {
    private final BookRepository books;
    private final CategoryRepository categories;

    public ImportedBookCleanupService(BookRepository books, CategoryRepository categories) {
        this.books = books;
        this.categories = categories;
    }

    @Transactional
    public int clean() {
        var oldCategory = categories.findAllByOrderByNameAsc().stream()
                .filter(category -> "Sách tham khảo Tiki".equals(category.getName()))
                .findFirst();
        if (oldCategory.isPresent()) {
            Category replacement = categories.findAllByOrderByNameAsc().stream()
                    .filter(category -> "Sách tham khảo".equals(category.getName()))
                    .findFirst()
                    .orElseGet(() -> categories.save(new Category("Sách tham khảo", "Sách tham khảo.")));
            var importedBooks = books.findByCategoryId(oldCategory.get().getId());
            importedBooks.forEach(book -> book.setCategory(replacement));
            books.saveAll(importedBooks);
            categories.delete(oldCategory.get());
        }

        var importedBooks = books.findByTikiProductIdIsNotNull();
        for (var book : importedBooks) {
            String description = book.getDescription();
            if (description == null) continue;
            String lower = description.toLowerCase(java.util.Locale.ROOT);
            int disclaimer = lower.indexOf("giá sản phẩm trên tiki");
            if (disclaimer >= 0) book.setDescription(description.substring(0, disclaimer).strip());
        }
        books.saveAll(importedBooks);
        return importedBooks.size();
    }
}
