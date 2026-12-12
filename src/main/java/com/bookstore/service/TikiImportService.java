package com.bookstore.service;

import com.bookstore.model.TikiBook;
import com.bookstore.model.TikiReview;
import com.bookstore.repository.TikiBookRepository;
import com.bookstore.repository.TikiReviewRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class TikiImportService {
    private static final String LISTING_API = "https://tiki.vn/api/personalish/v1/blocks/listings";
    private final TikiBookRepository books;
    private final TikiReviewRepository reviews;
    private final ObjectMapper mapper;
    private final TikiBookPromotionService promotionService;

    public TikiImportService(TikiBookRepository books, TikiReviewRepository reviews, ObjectMapper mapper,
                             TikiBookPromotionService promotionService) {
        this.books = books;
        this.reviews = reviews;
        this.mapper = mapper;
        this.promotionService = promotionService;
    }

    @Transactional
    public int importCategory(long categoryId, int pages) throws Exception {
        if (categoryId < 1 || pages < 1 || pages > 5) throw new IllegalArgumentException("Mã danh mục hoặc số trang không hợp lệ (tối đa 5 trang).");
        int imported = 0;
        for (int page = 1; page <= pages; page++) {
            String url = LISTING_API + "?limit=20&category=" + categoryId + "&page=" + page + "&sort=top_seller";
            JsonNode root = mapper.readTree(fetch(url));
            JsonNode products = root.path("data");
            if (!products.isArray() || products.isEmpty()) break;
            for (JsonNode item : products) {
                if (!isBook(item)) continue;
                String productId = text(item, "id");
                String title = text(item, "name");
                if (productId == null || title == null) continue;
                TikiBook book = books.findByTikiProductId(productId).orElseGet(TikiBook::new);
                book.setTikiProductId(productId);
                book.setTitle(title);
                book.setAuthor(first(text(item, "authors", 0, "name"), text(item, "author_name"), book.getAuthor()));
                book.setPublisher(first(text(item, "publisher"), book.getPublisher()));
                book.setPrice(number(item, "price"));
                book.setRatingAverage(number(item, "rating_average"));
                book.setReviewCount(integer(item, "review_count"));
                book.setImageUrl(first(text(item, "thumbnail_url"), text(item, "thumbnail")));
                String path = text(item, "url_path");
                book.setProductUrl(path == null ? "https://tiki.vn/" : path.startsWith("http") ? path : "https://tiki.vn/" + path);
                book.setDescription(first(text(item, "short_description"), book.getDescription()));
                books.save(book);
                enrichFromProductApi(book, item);
                promotionService.promote(book);
                importReviews(book);
                imported++;
            }
        }
        return imported;
    }

    private void enrichFromProductApi(TikiBook book, JsonNode listingItem) {
        try {
            String sellerProductId = text(listingItem, "seller_product_id");
            String url = "https://tiki.vn/api/v2/products/" + book.getTikiProductId() + (sellerProductId == null ? "" : "?spid=" + sellerProductId);
            JsonNode detail = mapper.readTree(fetch(url));
            JsonNode authors = detail.path("authors");
            String author = authors.isArray() && !authors.isEmpty()
                    ? java.util.stream.StreamSupport.stream(authors.spliterator(), false).map(a -> text(a, "name")).filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.joining(", "))
                    : text(authors, "name");
            book.setAuthor(first(author, text(detail, "author_name"), book.getAuthor()));
            book.setPublisher(first(text(detail, "publisher"), specification(detail, "publisher_vn"), specification(detail, "manufacturer"), book.getPublisher()));
            String description = first(text(detail, "description"), text(detail, "short_description"));
            if (description != null) book.setDescription(Jsoup.parse(description).text());
            book.setPrice(firstNumber(number(detail, "price"), book.getPrice()));
            book.setRatingAverage(firstNumber(number(detail, "rating_average"), book.getRatingAverage()));
            book.setReviewCount(firstInteger(integer(detail, "review_count"), book.getReviewCount()));
            book.setImageUrl(first(text(detail, "thumbnail_url"), book.getImageUrl()));
            books.save(book);
        } catch (Exception ignored) { /* listing data remains usable when product page is unavailable */ }
    }

    private void importReviews(TikiBook book) {
        try {
            String url = "https://tiki.vn/api/v2/reviews?product_id=" + book.getTikiProductId() + "&limit=10&page=1&sort=score|desc,id|desc,created_at|desc";
            JsonNode root = mapper.readTree(fetch(url));
            JsonNode data = root.path("data");
            if (!data.isArray()) return;
            for (JsonNode item : data) {
                String id = text(item, "id");
                if (id == null || reviews.existsByTikiReviewId(id)) continue;
                TikiReview review = new TikiReview();
                review.setTikiReviewId(id);
                review.setReviewerName(first(text(item, "created_by", "name"), "Người mua Tiki"));
                review.setRating(integer(item, "rating"));
                review.setContent(first(text(item, "content"), text(item, "title")));
                long epoch = item.path("created_at").asLong(0);
                if (epoch > 0) review.setReviewedAt(LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch), ZoneId.of("Asia/Ho_Chi_Minh")));
                book.addReview(review);
            }
            books.save(book);
        } catch (Exception ignored) { /* some products have disabled or unavailable review endpoints */ }
    }

    private String fetch(String url) throws Exception {
        Connection.Response response = Jsoup.connect(url).ignoreContentType(true).userAgent("Mozilla/5.0 (compatible; BookStoreCatalog/1.0)")
                .header("Accept", "application/json, text/plain, */*").referrer("https://tiki.vn/").timeout(15000).execute();
        if (response.statusCode() != 200) throw new IllegalStateException("Tiki phản hồi HTTP " + response.statusCode());
        return response.body();
    }
    private static String specification(JsonNode product, String code) {
        JsonNode attributes = product.path("specifications").path("attributes");
        if (!attributes.isArray()) return null;
        for (JsonNode attribute : attributes) if (code.equals(text(attribute, "code"))) return text(attribute, "value");
        return null;
    }
    private static Double firstNumber(Double first, Double second) { return first != null && first > 0 ? first : second; }
    private static Integer firstInteger(Integer first, Integer second) { return first != null ? first : second; }
    private static boolean isBook(JsonNode item) {
        String level = text(item.path("visible_impression_info").path("amplitude"), "category_l2_name");
        if (level != null) {
            String normalized = level.toLowerCase(java.util.Locale.ROOT);
            return normalized.contains("sách") || normalized.contains("book");
        }
        String path = first(text(item, "primary_category_path"), "");
        if (path.matches(".*/8322/316(/.*)?")) return true;
        String title = first(text(item, "name"), "").toLowerCase(java.util.Locale.ROOT);
        return title.contains("sách") || title.contains("truyện") || title.contains("book") || title.contains("comic");
    }
    private static String text(JsonNode node, String key) { JsonNode value = node.path(key); return value.isMissingNode() || value.isNull() || value.asText().isBlank() ? null : value.asText(); }
    private static String text(JsonNode node, String key, int index, String child) { JsonNode value = node.path(key); return value.isArray() && value.size() > index ? text(value.get(index), child) : null; }
    private static String text(JsonNode node, String parent, String child) { return text(node.path(parent), child); }
    private static Double number(JsonNode node, String key) { JsonNode n = node.path(key); return n.isNumber() ? n.asDouble() : null; }
    private static Integer integer(JsonNode node, String key) { JsonNode n = node.path(key); return n.isNumber() ? n.asInt() : null; }
    private static String first(String... values) { for (String value : values) if (value != null && !value.isBlank()) return value; return null; }
}
