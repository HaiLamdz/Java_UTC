package com.bookstore.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tiki_reviews")
public class TikiReview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tiki_review_id", nullable = false, unique = true, length = 80)
    private String tikiReviewId;
    @Column(name = "reviewer_name", length = 300)
    private String reviewerName;
    private Integer rating;
    @Lob
    private String content;
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
    @Column(name = "tiki_book_id", nullable = false)
    private Long tikiBookId;
    public Long getId() { return id; }
    public String getTikiReviewId() { return tikiReviewId; }
    public String getReviewerName() { return reviewerName; }
    public Integer getRating() { return rating; }
    public String getContent() { return content; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public Long getTikiBookId() { return tikiBookId; }
}
