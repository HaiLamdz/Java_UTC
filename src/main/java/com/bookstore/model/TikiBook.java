package com.bookstore.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tiki_books", uniqueConstraints = @UniqueConstraint(name = "uk_tiki_product", columnNames = "tiki_product_id"))
public class TikiBook {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tiki_product_id", nullable = false, unique = true, length = 40)
    private String tikiProductId;
    @Column(nullable = false, length = 300)
    private String title;
    @Column(length = 500)
    private String author;
    @Column(length = 500)
    private String publisher;
    @Column(length = 1000)
    private String productUrl;
    @Column(length = 1000)
    private String imageUrl;
    @Lob
    private String description;
    private Double price;
    @Column(name = "rating_average")
    private Double ratingAverage;
    @Column(name = "review_count")
    private Integer reviewCount;
    @Column(name = "imported_at")
    private LocalDateTime importedAt = LocalDateTime.now();
    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<TikiReview> reviews = new ArrayList<>();

    public Long getId() { return id; }
    public String getTikiProductId() { return tikiProductId; }
    public void setTikiProductId(String value) { tikiProductId = value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { title = value; }
    public String getAuthor() { return author; }
    public void setAuthor(String value) { author = value; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String value) { publisher = value; }
    public String getProductUrl() { return productUrl; }
    public void setProductUrl(String value) { productUrl = value; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String value) { imageUrl = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }
    public Double getPrice() { return price; }
    public void setPrice(Double value) { price = value; }
    public Double getRatingAverage() { return ratingAverage; }
    public void setRatingAverage(Double value) { ratingAverage = value; }
    public Integer getReviewCount() { return reviewCount; }
    public void setReviewCount(Integer value) { reviewCount = value; }
    public LocalDateTime getImportedAt() { return importedAt; }
    public List<TikiReview> getReviews() { return reviews; }
    public void addReview(TikiReview review) { reviews.add(review); review.setBook(this); }
}
