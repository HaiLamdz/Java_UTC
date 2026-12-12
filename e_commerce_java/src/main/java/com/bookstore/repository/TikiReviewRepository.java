package com.bookstore.repository;

import com.bookstore.model.TikiReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TikiReviewRepository extends JpaRepository<TikiReview, Long> {
    List<TikiReview> findByTikiBookIdOrderByReviewedAtDesc(Long tikiBookId);
    boolean existsByTikiReviewId(String tikiReviewId);
}
