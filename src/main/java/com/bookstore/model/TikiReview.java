package com.bookstore.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tiki_reviews", uniqueConstraints = @UniqueConstraint(name = "uk_tiki_review", columnNames = "tiki_review_id"))
public class TikiReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tiki_review_id", nullable = false, unique = true, length = 80)
    private String tikiReviewId;
    @Column(length = 300)
    private String reviewerName;
    private Integer rating;
    @Lob
    private String content;
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tiki_book_id", nullable = false)
    private TikiBook book;
    public Long getId() { return id; }
    public String getTikiReviewId() { return tikiReviewId; }
    public void setTikiReviewId(String value) { tikiReviewId = value; }
    public String getReviewerName() { return reviewerName; }
    public void setReviewerName(String value) { reviewerName = value; }
    public Integer getRating() { return rating; }
    public void setRating(Integer value) { rating = value; }
    public String getContent() { return content; }
    public void setContent(String value) { content = value; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime value) { reviewedAt = value; }
    public TikiBook getBook() { return book; }
    public void setBook(TikiBook value) { book = value; }
}
