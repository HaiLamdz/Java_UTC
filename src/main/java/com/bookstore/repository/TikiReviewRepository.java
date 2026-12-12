package com.bookstore.repository;

import com.bookstore.model.TikiReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TikiReviewRepository extends JpaRepository<TikiReview, Long> {
    boolean existsByTikiReviewId(String tikiReviewId);
    List<TikiReview> findByBookIdOrderByReviewedAtDesc(Long bookId);
}
