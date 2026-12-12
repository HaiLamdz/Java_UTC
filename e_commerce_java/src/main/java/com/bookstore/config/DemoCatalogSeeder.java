package com.bookstore.config;

import com.bookstore.model.Book;
import com.bookstore.model.BookVariant;
import com.bookstore.model.Category;
import com.bookstore.model.TikiBook;
import com.bookstore.model.TikiReview;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.CategoryRepository;
import com.bookstore.repository.TikiBookRepository;
import com.bookstore.repository.TikiReviewRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DemoCatalogSeeder {
    private final BookRepository books;
    private final CategoryRepository categories;
    private final TikiBookRepository sourceBooks;
    private final TikiReviewRepository sourceReviews;
    private final ObjectMapper objectMapper;

    public DemoCatalogSeeder(BookRepository books, CategoryRepository categories,
                             TikiBookRepository sourceBooks, TikiReviewRepository sourceReviews,
                             ObjectMapper objectMapper) {
        this.books = books;
        this.categories = categories;
        this.sourceBooks = sourceBooks;
        this.sourceReviews = sourceReviews;
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedDemoCatalog() {
        try (InputStream input = new ClassPathResource("demo/catalog.json").getInputStream()) {
            JsonNode catalog = objectMapper.readTree(input);
            int bookCount = 0;
            int reviewCount = 0;

            for (JsonNode item : catalog.path("books")) {
                String productId = text(item, "productId", null);
                if (productId == null || productId.isBlank()) continue;

                Category category = findOrCreateCategory(text(item, "category", "Sách tham khảo"));
                Book book = books.findByTikiProductId(productId).orElseGet(Book::new);
                boolean newBook = book.getId() == null;
                book.setTikiProductId(productId);
                book.setTitle(text(item, "title", "Sách mới"));
                book.setAuthor(text(item, "author", "Chưa cập nhật"));
                book.setPublisher(text(item, "publisher", null));
                book.setPublishYear(integer(item, "publishYear"));
                book.setIsbn(text(item, "isbn", null));
                book.setDescription(text(item, "description", null));
                book.setImageUrl(text(item, "imageUrl", null));
                book.setCategory(category);
                book.setFeatured(false);
                book.setSourceRatingAverage(decimal(item, "ratingAverage"));
                book.setSourceReviewCount(integer(item, "reviewCount"));

                if (newBook || book.getVariants().isEmpty()) {
                    for (JsonNode variantData : item.path("variants")) {
                        BookVariant variant = new BookVariant();
                        variant.setVariantName(text(variantData, "name", "Bìa mềm"));
                        variant.setSku(text(variantData, "sku", "BOOK-" + productId));
                        variant.setPrice(decimal(variantData, "price") == null ? 0.0 : decimal(variantData, "price"));
                        variant.setOriginalPrice(decimal(variantData, "originalPrice"));
                        variant.setStockQuantity(integer(variantData, "stock") == null ? 20 : integer(variantData, "stock"));
                        variant.setIsDefault(variantData.path("isDefault").asBoolean(false));
                        variant.setImageUrl(text(variantData, "imageUrl", null));
                        book.addVariant(variant);
                    }
                }
                books.save(book);
                bookCount++;

                TikiBook source = sourceBooks.findByTikiProductId(productId).orElseGet(TikiBook::new);
                source.setTikiProductId(productId);
                source = sourceBooks.save(source);

                for (JsonNode reviewData : item.path("reviews")) {
                    String reviewId = text(reviewData, "reviewId", null);
                    if (reviewId == null || sourceReviews.existsByTikiReviewId(reviewId)) continue;
                    TikiReview review = new TikiReview();
                    review.setTikiReviewId(reviewId);
                    review.setReviewerName(text(reviewData, "reviewerName", "Người mua"));
                    review.setRating(integer(reviewData, "rating"));
                    review.setContent(text(reviewData, "content", null));
                    review.setReviewedAt(dateTime(reviewData, "reviewedAt"));
                    review.setTikiBookId(source.getId());
                    sourceReviews.save(review);
                    reviewCount++;
                }
            }
            System.out.printf("Loaded demo catalog: %d books, %d reviews.%n", bookCount, reviewCount);
        } catch (Exception e) {
            throw new IllegalStateException("Could not load bundled demo catalog", e);
        }
    }

    private Category findOrCreateCategory(String name) {
        List<Category> all = categories.findAllByOrderByNameAsc();
        return all.stream().filter(c -> c.getName() != null && c.getName().equalsIgnoreCase(name)).findFirst()
                .orElseGet(() -> categories.save(new Category(name, name + " và các ấn phẩm liên quan.")));
    }

    private static String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? fallback : value.asText();
    }

    private static Integer integer(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asInt();
    }

    private static Double decimal(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asDouble();
    }

    private static LocalDateTime dateTime(JsonNode node, String field) {
        String value = text(node, field, null);
        return value == null || value.isBlank() ? null : LocalDateTime.parse(value);
    }
}
