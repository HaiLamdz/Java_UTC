package com.bookstore.config;

import com.bookstore.model.Book;
import com.bookstore.model.BookVariant;
import com.bookstore.model.Category;
import com.bookstore.model.ImportedBookReview;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.CategoryRepository;
import com.bookstore.repository.ImportedBookReviewRepository;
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
    private final ImportedBookReviewRepository importedReviews;
    private final ObjectMapper objectMapper;

    public DemoCatalogSeeder(BookRepository books, CategoryRepository categories,
                             ImportedBookReviewRepository importedReviews,
                             ObjectMapper objectMapper) {
        this.books = books;
        this.categories = categories;
        this.importedReviews = importedReviews;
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

                for (JsonNode reviewData : item.path("reviews")) {
                    String sourceReviewId = text(reviewData, "reviewId", null);
                    String content = text(reviewData, "content", null);
                    Integer rating = integer(reviewData, "rating");
                    if (sourceReviewId == null || sourceReviewId.isBlank()
                            || content == null || content.isBlank()
                            || rating == null || rating < 1 || rating > 5
                            || importedReviews.existsByBook_IdAndSourceReviewId(book.getId(), sourceReviewId)) {
                        continue;
                    }

                    ImportedBookReview importedReview = new ImportedBookReview();
                    importedReview.setBook(book);
                    importedReview.setSourceReviewId(sourceReviewId);
                    String reviewerName = text(reviewData, "reviewerName", "Độc giả");
                    importedReview.setReviewerName(reviewerName == null || reviewerName.isBlank()
                            ? "Độc giả" : reviewerName.trim());
                    importedReview.setRating(rating);
                    importedReview.setContent(content);
                    importedReview.setReviewedAt(dateTime(reviewData, "reviewedAt"));
                    importedReviews.save(importedReview);
                    reviewCount++;
                }
            }
            System.out.printf("Loaded demo catalog: %d books, %d sample reviews.%n", bookCount, reviewCount);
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
