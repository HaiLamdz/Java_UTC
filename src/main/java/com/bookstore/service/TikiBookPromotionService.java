package com.bookstore.service;

import com.bookstore.model.Book;
import com.bookstore.model.BookVariant;
import com.bookstore.model.Category;
import com.bookstore.model.TikiBook;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.BookVariantRepository;
import com.bookstore.repository.CategoryRepository;
import com.bookstore.repository.TikiBookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TikiBookPromotionService {
    private static final int DEMO_STOCK = 20;
    private final TikiBookRepository tikiBooks;
    private final BookRepository books;
    private final BookVariantRepository variants;
    private final CategoryRepository categories;

    public TikiBookPromotionService(TikiBookRepository tikiBooks, BookRepository books,
                                    BookVariantRepository variants, CategoryRepository categories) {
        this.tikiBooks = tikiBooks;
        this.books = books;
        this.variants = variants;
        this.categories = categories;
    }

    @Transactional
    public int promoteAll() {
        Category category = categories.findByName("Sách tham khảo")
                .orElseGet(() -> categories.save(new Category("Sách tham khảo", "Sách tham khảo.")));
        List<TikiBook> imported = tikiBooks.findAll();
        for (TikiBook source : imported) promote(source, category);
        return imported.size();
    }

    @Transactional
    public Book promote(TikiBook source) {
        Category category = categories.findByName("Sách tham khảo")
                .orElseGet(() -> categories.save(new Category("Sách tham khảo", "Sách tham khảo.")));
        return promote(source, category);
    }

    private Book promote(TikiBook source, Category category) {
        Book book = books.findByTikiProductId(source.getTikiProductId()).orElseGet(Book::new);
        book.setTikiProductId(source.getTikiProductId());
        book.setTitle(limit(source.getTitle(), 200));
        book.setAuthor(limit(first(source.getAuthor(), "Chưa cập nhật"), 100));
        book.setPublisher(limit(source.getPublisher(), 100));
        book.setDescription(source.getDescription());
        book.setImageUrl(limit(source.getImageUrl(), 500));
        book.setCategory(category);
        book.setSourceRatingAverage(source.getRatingAverage());
        book.setSourceReviewCount(source.getReviewCount());
        book.setFeatured(false);

        String sku = "TIKI-" + source.getTikiProductId();
        BookVariant variant = variants.findBySku(sku).orElseGet(() -> {
            BookVariant created = new BookVariant();
            created.setVariantName("Bìa mềm");
            created.setSku(sku);
            created.setStockQuantity(DEMO_STOCK);
            created.setIsDefault(true);
            book.addVariant(created);
            return created;
        });
        variant.setPrice(source.getPrice() == null ? 0.0 : source.getPrice());
        variant.setOriginalPrice(null);
        variant.setStockQuantity(DEMO_STOCK);
        variant.setIsDefault(true);
        if (!book.getVariants().contains(variant)) book.addVariant(variant);
        return books.save(book);
    }

    private static String first(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
    private static String limit(String value, int max) { return value != null && value.length() > max ? value.substring(0, max) : value; }
}
